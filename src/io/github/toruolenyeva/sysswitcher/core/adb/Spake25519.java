package io.github.toruolenyeva.sysswitcher.core.adb;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Arrays;

/**
 * Pure-Java implementation of BoringSSL's spake25519 (Ed25519 SPAKE2).
 * Matches google/boringssl crypto/curve25519/spake25519.cc bit-for-bit,
 * including the bottom-3-bit cofactor hack on password_scalar and the
 * 64-byte SHA-512 password_hash transcript entry.
 */
public final class Spake25519 {

    public static final int MSG_SIZE = 32;
    public static final int KEY_SIZE = 64;

    private static final BigInteger ONE = BigInteger.ONE;
    private static final BigInteger ZERO = BigInteger.ZERO;
    private static final BigInteger TWO = BigInteger.valueOf(2);
    private static final BigInteger THREE = BigInteger.valueOf(3);
    private static final BigInteger FIVE = BigInteger.valueOf(5);
    private static final BigInteger EIGHT = BigInteger.valueOf(8);

    // Ed25519 prime field p = 2^255 - 19
    private static final BigInteger P = ONE.shiftLeft(255).subtract(BigInteger.valueOf(19));
    // Subgroup prime order L = 2^252 + 27742317777372353535851937790883648493
    private static final BigInteger L = ONE.shiftLeft(252)
            .add(new BigInteger("27742317777372353535851937790883648493"));
    // Twisted Edwards parameter d = -121665 / 121666 mod p
    private static final BigInteger D = BigInteger.valueOf(-121665)
            .multiply(BigInteger.valueOf(121666).modInverse(P)).mod(P);
    // sqrt(-1) mod p = 2^((p-1)/4) mod p
    private static final BigInteger SQRT_M1 = TWO.modPow(P.subtract(ONE).shiftRight(2), P);
    private static final BigInteger EXP_P_PLUS_3_DIV_8 = P.add(THREE).shiftRight(3);

    // Base point B
    private static final Point BASE = makeBasePoint();
    // BoringSSL SPAKE2 fixed points M and N (from crypto/curve25519/spake25519.cc)
    static final Point POINT_M = new Point(
            new BigInteger("31406539342727633121250288103050113562375374900226415211311216773867585644232"),
            new BigInteger("21177308356423958466833845032658859666296341766942662650232962324899758529114")
    );
    static final Point POINT_N = new Point(
            new BigInteger("49918732221787544735331783592030787422991506689877079631459872391322455579424"),
            new BigInteger("54629554431565467720832445949441049581317094546788069926228343916274969994000")
    );

    public static final byte[] ADB_CLIENT_NAME = "adb pair client\0".getBytes(StandardCharsets.US_ASCII);
    public static final byte[] ADB_SERVER_NAME = "adb pair server\0".getBytes(StandardCharsets.US_ASCII);

    public enum Role {
        ALICE,
        BOB
    }

    private final Role role;
    private final byte[] myName;
    private final byte[] theirName;

    private BigInteger privateScalar;
    private BigInteger passwordScalar;
    private byte[] passwordHash;
    private byte[] myMsg;
    private boolean msgGenerated;
    private boolean keyGenerated;

    public Spake25519(Role role, byte[] myName, byte[] theirName) {
        this.role = role;
        this.myName = Arrays.copyOf(myName, myName.length);
        this.theirName = Arrays.copyOf(theirName, theirName.length);
    }

    public byte[] generateMessage(byte[] password) {
        if (msgGenerated) {
            throw new IllegalStateException("SPAKE2 message already generated");
        }
        byte[] rnd = new byte[64];
        new SecureRandom().nextBytes(rnd);
        BigInteger priv = fromLittleEndian(rnd).mod(L).shiftLeft(3);
        this.privateScalar = priv;

        Point pPoint = scalarMul(BASE, priv);

        byte[] pwHash = sha512(password);
        this.passwordHash = pwHash;

        // BoringSSL password_scalar hack: reduce mod L, then add L, 2L, 4L to clear bottom 3 bits.
        BigInteger pwScalar = fromLittleEndian(pwHash).mod(L);
        if (pwScalar.testBit(0)) pwScalar = pwScalar.add(L);
        if (pwScalar.testBit(1)) pwScalar = pwScalar.add(L.shiftLeft(1));
        if (pwScalar.testBit(2)) pwScalar = pwScalar.add(L.shiftLeft(2));
        this.passwordScalar = pwScalar;

        Point mask = scalarMul(role == Role.ALICE ? POINT_M : POINT_N, pwScalar);
        Point pStar = add(pPoint, mask);
        this.myMsg = encodePoint(pStar);
        this.msgGenerated = true;
        return Arrays.copyOf(myMsg, myMsg.length);
    }

    public byte[] processMessage(byte[] theirMsg) {
        if (!msgGenerated || keyGenerated) {
            throw new IllegalStateException("Invalid SPAKE2 state");
        }
        if (theirMsg == null || theirMsg.length != MSG_SIZE) {
            throw new IllegalArgumentException("Expected 32-byte peer SPAKE2 message");
        }
        Point qStar = decodePoint(theirMsg);
        if (qStar == null) {
            throw new IllegalArgumentException("Peer SPAKE2 message is not a valid Ed25519 point");
        }

        Point peerMask = scalarMul(role == Role.ALICE ? POINT_N : POINT_M, passwordScalar);
        Point q = add(qStar, negate(peerMask));
        Point dhShared = scalarMul(q, privateScalar);
        byte[] dhEncoded = encodePoint(dhShared);

        MessageDigest sha = newSha512();
        if (role == Role.ALICE) {
            updateLengthPrefixed(sha, myName);
            updateLengthPrefixed(sha, theirName);
            updateLengthPrefixed(sha, myMsg);
            updateLengthPrefixed(sha, theirMsg);
        } else {
            updateLengthPrefixed(sha, theirName);
            updateLengthPrefixed(sha, myName);
            updateLengthPrefixed(sha, theirMsg);
            updateLengthPrefixed(sha, myMsg);
        }
        updateLengthPrefixed(sha, dhEncoded);
        updateLengthPrefixed(sha, passwordHash);

        this.keyGenerated = true;
        return sha.digest();
    }

    private static void updateLengthPrefixed(MessageDigest sha, byte[] data) {
        byte[] lenLe = new byte[8];
        long len = data.length;
        for (int i = 0; i < 8; i++) {
            lenLe[i] = (byte) (len & 0xFF);
            len >>>= 8;
        }
        sha.update(lenLe);
        sha.update(data);
    }

    static byte[] encodePoint(Point pt) {
        BigInteger zInv = pt.z.modInverse(P);
        BigInteger x = pt.x.multiply(zInv).mod(P);
        BigInteger y = pt.y.multiply(zInv).mod(P);
        byte[] out = toLittleEndian32(y);
        if (x.testBit(0)) {
            out[31] |= (byte) 0x80;
        }
        return out;
    }

    static Point decodePoint(byte[] enc) {
        if (enc.length != 32) return null;
        boolean xSign = (enc[31] & 0x80) != 0;
        byte[] yBytes = Arrays.copyOf(enc, 32);
        yBytes[31] &= 0x7F;
        BigInteger y = fromLittleEndian(yBytes);
        if (y.compareTo(P) >= 0) return null;

        // x^2 = (y^2 - 1) / (d*y^2 + 1) mod p
        BigInteger y2 = y.multiply(y).mod(P);
        BigInteger u = y2.subtract(ONE).mod(P);
        BigInteger v = D.multiply(y2).add(ONE).mod(P);
        if (v.signum() == 0) return null;
        BigInteger x2 = u.multiply(v.modInverse(P)).mod(P);

        BigInteger x = x2.modPow(EXP_P_PLUS_3_DIV_8, P);
        if (!x.multiply(x).mod(P).equals(x2)) {
            x = x.multiply(SQRT_M1).mod(P);
            if (!x.multiply(x).mod(P).equals(x2)) {
                return null;
            }
        }
        if (x.signum() == 0 && xSign) return null;
        if (x.testBit(0) != xSign) {
            x = P.subtract(x);
        }
        return new Point(x, y);
    }

    private static Point makeBasePoint() {
        BigInteger y = BigInteger.valueOf(4).multiply(FIVE.modInverse(P)).mod(P);
        byte[] enc = toLittleEndian32(y);
        return decodePoint(enc);
    }

    private static Point negate(Point a) {
        return new Point(P.subtract(a.x).mod(P), a.y, a.z, P.subtract(a.t).mod(P));
    }

    // Complete extended twisted Edwards addition (a = -1): RFC 8032 section 5.1.4.
    private static Point add(Point p1, Point p2) {
        BigInteger A = p1.y.subtract(p1.x).multiply(p2.y.subtract(p2.x)).mod(P);
        BigInteger B = p1.y.add(p1.x).multiply(p2.y.add(p2.x)).mod(P);
        BigInteger C = TWO.multiply(D).multiply(p1.t).multiply(p2.t).mod(P);
        BigInteger Dv = TWO.multiply(p1.z).multiply(p2.z).mod(P);
        BigInteger E = B.subtract(A).mod(P);
        BigInteger F = Dv.subtract(C).mod(P);
        BigInteger G = Dv.add(C).mod(P);
        BigInteger H = B.add(A).mod(P);
        return new Point(
                E.multiply(F).mod(P),
                G.multiply(H).mod(P),
                F.multiply(G).mod(P),
                E.multiply(H).mod(P)
        );
    }

    private static Point scalarMul(Point base, BigInteger scalar) {
        Point result = Point.IDENTITY;
        Point addend = base;
        int bits = scalar.bitLength();
        for (int i = 0; i < bits; i++) {
            if (scalar.testBit(i)) {
                result = add(result, addend);
            }
            addend = add(addend, addend);
        }
        return result;
    }

    private static BigInteger fromLittleEndian(byte[] le) {
        byte[] be = new byte[le.length + 1];
        for (int i = 0; i < le.length; i++) {
            be[le.length - i] = le[i];
        }
        return new BigInteger(be);
    }

    private static byte[] toLittleEndian32(BigInteger v) {
        byte[] be = v.mod(P).toByteArray();
        byte[] out = new byte[32];
        for (int i = 0; i < 32 && i < be.length; i++) {
            out[i] = be[be.length - 1 - i];
        }
        return out;
    }

    private static byte[] sha512(byte[] data) {
        MessageDigest md = newSha512();
        return md.digest(data);
    }

    private static MessageDigest newSha512() {
        try {
            return MessageDigest.getInstance("SHA-512");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-512 unavailable", e);
        }
    }

    static final class Point {
        static final Point IDENTITY = new Point(ZERO, ONE, ONE, ZERO);
        final BigInteger x, y, z, t;

        Point(BigInteger x, BigInteger y) {
            this.x = x.mod(P);
            this.y = y.mod(P);
            this.z = ONE;
            this.t = this.x.multiply(this.y).mod(P);
        }

        Point(BigInteger x, BigInteger y, BigInteger z, BigInteger t) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.t = t;
        }
    }
}

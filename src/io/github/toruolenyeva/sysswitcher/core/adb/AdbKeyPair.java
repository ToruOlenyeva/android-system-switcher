package io.github.toruolenyeva.sysswitcher.core.adb;

import android.content.Context;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

import javax.net.ssl.KeyManager;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLEngine;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509ExtendedKeyManager;
import javax.net.ssl.X509TrustManager;
import java.net.Socket;
import java.security.Principal;

/**
 * Pure-Java persistent RSA-2048 ADB identity, self-signed X.509v3 certificate builder,
 * AOSP 524-byte RSAPublicKey encoder, and TLS 1.3 SSLContext factory.
 */
public final class AdbKeyPair {

    private static final int KEY_BITS = 2048;
    private static final int MODULUS_BYTES = 256;
    private static final int MODULUS_WORDS = 64;
    private static final int ADB_PUBKEY_SIZE = 524;
    private static final String KEY_IDENTITY = "system-switcher@android";

    private static final String FILE_PRIV = "adb_rsa_priv.pk8";
    private static final String FILE_PUB = "adb_rsa_pub.spki";
    private static final String FILE_CERT = "adb_cert.der";

    // SHA256withRSA OID: 1.2.840.113549.1.1.11
    private static final byte[] OID_SHA256_WITH_RSA = new byte[]{
            0x2A, (byte) 0x86, 0x48, (byte) 0x86, (byte) 0xF7, 0x0D, 0x01, 0x01, 0x0B
    };
    // commonName OID: 2.5.4.3
    private static final byte[] OID_COMMON_NAME = new byte[]{0x55, 0x04, 0x03};

    private final RSAPrivateKey privateKey;
    private final RSAPublicKey publicKey;
    private final X509Certificate certificate;

    public AdbKeyPair(RSAPrivateKey privateKey, RSAPublicKey publicKey, X509Certificate certificate) {
        this.privateKey = privateKey;
        this.publicKey = publicKey;
        this.certificate = certificate;
    }

    public static synchronized AdbKeyPair loadOrCreate(Context ctx) throws Exception {
        return loadOrCreate(ctx.getFilesDir());
    }

    public static synchronized AdbKeyPair loadOrCreate(File dir) throws Exception {
        File privFile = new File(dir, FILE_PRIV);
        File pubFile = new File(dir, FILE_PUB);
        File certFile = new File(dir, FILE_CERT);

        if (privFile.exists() && pubFile.exists() && certFile.exists()) {
            try {
                KeyFactory kf = KeyFactory.getInstance("RSA");
                RSAPrivateKey priv = (RSAPrivateKey) kf.generatePrivate(
                        new PKCS8EncodedKeySpec(readBytes(privFile)));
                RSAPublicKey pub = (RSAPublicKey) kf.generatePublic(
                        new X509EncodedKeySpec(readBytes(pubFile)));
                CertificateFactory cf = CertificateFactory.getInstance("X.509");
                X509Certificate cert = (X509Certificate) cf.generateCertificate(
                        new ByteArrayInputStream(readBytes(certFile)));
                return new AdbKeyPair(priv, pub, cert);
            } catch (Exception ignored) {
                // Regenerate cleanly if persisted key files are corrupted.
            }
        }

        AdbKeyPair generated = generate();
        if (!dir.exists()) {
            dir.mkdirs();
        }
        writeBytes(privFile, generated.privateKey.getEncoded());
        writeBytes(pubFile, generated.publicKey.getEncoded());
        writeBytes(certFile, generated.certificate.getEncoded());
        return generated;
    }

    public static AdbKeyPair generate() throws Exception {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(KEY_BITS, new SecureRandom());
        KeyPair kp = kpg.generateKeyPair();
        RSAPrivateKey priv = (RSAPrivateKey) kp.getPrivate();
        RSAPublicKey pub = (RSAPublicKey) kp.getPublic();
        byte[] certDer = buildSelfSignedX509Der(priv, pub, "SystemSwitcher");
        CertificateFactory cf = CertificateFactory.getInstance("X.509");
        X509Certificate cert = (X509Certificate) cf.generateCertificate(new ByteArrayInputStream(certDer));
        return new AdbKeyPair(priv, pub, cert);
    }

    public X509Certificate getCertificate() {
        return certificate;
    }

    public SSLContext createSslContext() throws Exception {
        // Always present our self-signed client certificate during mTLS regardless of adbd's CertificateRequest issuer filter.
        KeyManager[] km = new KeyManager[]{
                new X509ExtendedKeyManager() {
                    @Override
                    public String[] getClientAliases(String keyType, Principal[] issuers) {
                        return new String[]{"adb"};
                    }

                    @Override
                    public String chooseClientAlias(String[] keyType, Principal[] issuers, Socket socket) {
                        return "adb";
                    }

                    @Override
                    public String chooseEngineClientAlias(String[] keyType, Principal[] issuers, SSLEngine engine) {
                        return "adb";
                    }

                    @Override
                    public String[] getServerAliases(String keyType, Principal[] issuers) {
                        return new String[0];
                    }

                    @Override
                    public String chooseServerAlias(String keyType, Principal[] issuers, Socket socket) {
                        return null;
                    }

                    @Override
                    public X509Certificate[] getCertificateChain(String alias) {
                        return new X509Certificate[]{certificate};
                    }

                    @Override
                    public PrivateKey getPrivateKey(String alias) {
                        return privateKey;
                    }
                }
        };

        TrustManager[] trustAll = new TrustManager[]{
                new X509TrustManager() {
                    @Override
                    public void checkClientTrusted(X509Certificate[] chain, String authType) {
                    }

                    @Override
                    public void checkServerTrusted(X509Certificate[] chain, String authType) {
                    }

                    @Override
                    public X509Certificate[] getAcceptedIssuers() {
                        return new X509Certificate[0];
                    }
                }
        };

        SSLContext ctx = SSLContext.getInstance("TLSv1.3");
        ctx.init(km, trustAll, new SecureRandom());
        return ctx;
    }

    /**
     * Builds the 8192-byte AOSP PeerInfo structure carrying ADB's Base64 RSA public key.
     */
    public byte[] buildPeerInfo() {
        byte[] raw = encodeAndroidRsaPublicKey(publicKey);
        String b64 = Base64.getEncoder().encodeToString(raw);
        byte[] line = (b64 + " " + KEY_IDENTITY + "\0").getBytes(StandardCharsets.US_ASCII);
        byte[] peerInfo = new byte[8192];
        peerInfo[0] = 0; // PeerInfo::ADB_RSA_PUB_KEY
        int copyLen = Math.min(line.length, peerInfo.length - 1);
        System.arraycopy(line, 0, peerInfo, 1, copyLen);
        return peerInfo;
    }

    /**
     * Encodes an RSA-2048 public key into AOSP's 524-byte libcrypto_utils RSAPublicKey layout.
     */
    public static byte[] encodeAndroidRsaPublicKey(RSAPublicKey key) {
        BigInteger n = key.getModulus();
        BigInteger e = key.getPublicExponent();
        if (n.bitLength() != KEY_BITS) {
            throw new IllegalArgumentException("Expected 2048-bit RSA modulus, got " + n.bitLength());
        }

        BigInteger r32 = BigInteger.ONE.shiftLeft(32);
        BigInteger n0 = n.mod(r32);
        BigInteger n0inv = r32.subtract(n0.modInverse(r32)).mod(r32);

        BigInteger r = BigInteger.ONE.shiftLeft(KEY_BITS);
        BigInteger rr = r.multiply(r).mod(n);

        byte[] modLe = toFixedLittleEndian(n, MODULUS_BYTES);
        byte[] rrLe = toFixedLittleEndian(rr, MODULUS_BYTES);

        ByteBuffer buf = ByteBuffer.allocate(ADB_PUBKEY_SIZE).order(ByteOrder.LITTLE_ENDIAN);
        buf.putInt(MODULUS_WORDS);
        buf.putInt(n0inv.intValue());
        buf.put(modLe);
        buf.put(rrLe);
        buf.putInt(e.intValue());
        return buf.array();
    }

    private static byte[] toFixedLittleEndian(BigInteger val, int len) {
        byte[] be = val.toByteArray();
        byte[] padded = new byte[len];
        if (be.length > len) {
            int offset = be.length - len;
            System.arraycopy(be, offset, padded, 0, len);
        } else {
            System.arraycopy(be, 0, padded, len - be.length, be.length);
        }
        byte[] le = new byte[len];
        for (int i = 0; i < len; i++) {
            le[i] = padded[len - 1 - i];
        }
        return le;
    }

    private static byte[] buildSelfSignedX509Der(PrivateKey priv, PublicKey pub, String cn) throws Exception {
        byte[] serialBytes = new byte[16];
        new SecureRandom().nextBytes(serialBytes);
        serialBytes[0] &= 0x7F;
        if (serialBytes[0] == 0) serialBytes[0] = 1;

        byte[] version = derTlv(0xA0, derTlv(0x02, new byte[]{0x02})); // v3
        byte[] serial = derTlv(0x02, serialBytes);
        byte[] sigAlg = derSequence(concat(derTlv(0x06, OID_SHA256_WITH_RSA), new byte[]{0x05, 0x00}));
        byte[] cnBytes = cn.getBytes(StandardCharsets.UTF_8);
        byte[] rdn = derTlv(0x31, derSequence(concat(derTlv(0x06, OID_COMMON_NAME), derTlv(0x0C, cnBytes))));
        byte[] name = derSequence(rdn);
        byte[] validity = derSequence(concat(
                derTlv(0x17, "240101000000Z".getBytes(StandardCharsets.US_ASCII)),
                derTlv(0x17, "491231235959Z".getBytes(StandardCharsets.US_ASCII))
        ));
        byte[] spki = pub.getEncoded();

        byte[] tbs = derSequence(concat(version, serial, sigAlg, name, validity, name, spki));

        Signature signer = Signature.getInstance("SHA256withRSA");
        signer.initSign(priv);
        signer.update(tbs);
        byte[] sigBytes = signer.sign();

        byte[] sigBitString = derTlv(0x03, concat(new byte[]{0x00}, sigBytes));
        return derSequence(concat(tbs, sigAlg, sigBitString));
    }

    private static byte[] derSequence(byte[] content) {
        return derTlv(0x30, content);
    }

    private static byte[] derTlv(int tag, byte[] content) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(content.length + 5);
        out.write(tag);
        int len = content.length;
        if (len < 0x80) {
            out.write(len);
        } else if (len < 0x100) {
            out.write(0x81);
            out.write(len);
        } else if (len < 0x10000) {
            out.write(0x82);
            out.write((len >> 8) & 0xFF);
            out.write(len & 0xFF);
        } else {
            out.write(0x83);
            out.write((len >> 16) & 0xFF);
            out.write((len >> 8) & 0xFF);
            out.write(len & 0xFF);
        }
        out.write(content, 0, len);
        return out.toByteArray();
    }

    private static byte[] concat(byte[]... arrays) {
        int total = 0;
        for (byte[] a : arrays) total += a.length;
        byte[] out = new byte[total];
        int pos = 0;
        for (byte[] a : arrays) {
            System.arraycopy(a, 0, out, pos, a.length);
            pos += a.length;
        }
        return out;
    }

    private static byte[] readBytes(File f) throws IOException {
        try (FileInputStream in = new FileInputStream(f);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) >= 0) {
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        }
    }

    private static void writeBytes(File f, byte[] data) throws IOException {
        try (FileOutputStream out = new FileOutputStream(f)) {
            out.write(data);
        }
    }
}

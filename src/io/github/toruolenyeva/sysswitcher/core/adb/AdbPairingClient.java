package io.github.toruolenyeva.sysswitcher.core.adb;

import android.net.ssl.SSLSockets;
import android.os.Build;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;

/**
 * Pure-Java Android 11+ Wireless ADB TLS pairing client matching AOSP pairing_connection.cpp.
 * Uses Android 12+ public SSLSockets.exportKeyingMaterial (with Conscrypt reflection fallback for API 30).
 */
public final class AdbPairingClient {

    private static final int PACKET_VERSION = 1;
    private static final int TYPE_SPAKE2_MSG = 0;
    private static final int TYPE_PEER_INFO = 1;
    private static final int EXPORTED_KEY_SIZE = 64;
    private static final String EXPORTED_KEY_LABEL = "adb-label\0";
    private static final int PEER_INFO_SIZE = 8192;
    private static final int MAX_PAYLOAD_SIZE = PEER_INFO_SIZE * 2;
    private static final int GCM_TAG_BITS = 128;
    private static final byte[] HKDF_INFO = "adb pairing_auth aes-128-gcm key"
            .getBytes(StandardCharsets.US_ASCII);

    private AdbPairingClient() {
    }

    public static void pair(String host, int port, String pairingCode, AdbKeyPair keyPair) throws Exception {
        if (pairingCode == null || pairingCode.trim().isEmpty()) {
            throw new IllegalArgumentException("Empty pairing code");
        }
        String code = pairingCode.trim();
        SSLContext sslCtx = keyPair.createSslContext();

        try (Socket raw = new Socket()) {
            raw.connect(new InetSocketAddress(host, port), 8000);
            raw.setSoTimeout(12000);
            try (SSLSocket ssl = (SSLSocket) sslCtx.getSocketFactory().createSocket(raw, host, port, true)) {
                ssl.setUseClientMode(true);
                ssl.setEnabledProtocols(new String[]{"TLSv1.3"});
                ssl.startHandshake();

                byte[] ekm = exportKeyingMaterial(ssl, EXPORTED_KEY_LABEL, EXPORTED_KEY_SIZE);
                byte[] codeBytes = code.getBytes(StandardCharsets.UTF_8);
                byte[] password = new byte[codeBytes.length + ekm.length];
                System.arraycopy(codeBytes, 0, password, 0, codeBytes.length);
                System.arraycopy(ekm, 0, password, codeBytes.length, ekm.length);

                Spake25519 spake = new Spake25519(
                        Spake25519.Role.ALICE,
                        Spake25519.ADB_CLIENT_NAME,
                        Spake25519.ADB_SERVER_NAME);
                byte[] ourMsg = spake.generateMessage(password);

                DataInputStream in = new DataInputStream(ssl.getInputStream());
                DataOutputStream out = new DataOutputStream(ssl.getOutputStream());

                // 1. Exchange SPAKE2 messages
                writePacket(out, TYPE_SPAKE2_MSG, ourMsg);
                byte[] theirMsg = readPacket(in, TYPE_SPAKE2_MSG);

                // 2. Derive shared key & HKDF-SHA256 AES-128-GCM key
                byte[] keyMaterial = spake.processMessage(theirMsg);
                byte[] aesKey = hkdfSha256(keyMaterial, HKDF_INFO, 16);
                SecretKeySpec keySpec = new SecretKeySpec(aesKey, "AES");

                // 3. Encrypt and exchange 8192-byte PeerInfo
                byte[] ourPeerInfo = keyPair.buildPeerInfo();
                byte[] encPeerInfo = gcmEncrypt(keySpec, 0L, ourPeerInfo);
                writePacket(out, TYPE_PEER_INFO, encPeerInfo);

                byte[] theirEncPeerInfo = readPacket(in, TYPE_PEER_INFO);
                byte[] theirPeerInfo = gcmDecrypt(keySpec, 0L, theirEncPeerInfo);
                if (theirPeerInfo.length != PEER_INFO_SIZE) {
                    throw new IOException("Unexpected PeerInfo size: " + theirPeerInfo.length);
                }
            }
        }
    }

    private static byte[] exportKeyingMaterial(SSLSocket socket, String label, int length) throws Exception {
        if (Build.VERSION.SDK_INT >= 31) {
            byte[] res = SSLSockets.exportKeyingMaterial(socket, label, null, length);
            if (res == null || res.length != length) {
                throw new IOException("SSLSockets.exportKeyingMaterial returned invalid data");
            }
            return res;
        }
        Class<?> conscrypt = Class.forName("com.android.org.conscrypt.Conscrypt");
        Method m = conscrypt.getMethod(
                "exportKeyingMaterial", SSLSocket.class, String.class, byte[].class, int.class);
        byte[] res = (byte[]) m.invoke(null, socket, label, null, length);
        if (res == null || res.length != length) {
            throw new IOException("Conscrypt.exportKeyingMaterial returned invalid data");
        }
        return res;
    }

    private static void writePacket(DataOutputStream out, int type, byte[] payload) throws IOException {
        ByteBuffer header = ByteBuffer.allocate(6).order(ByteOrder.BIG_ENDIAN);
        header.put((byte) PACKET_VERSION);
        header.put((byte) type);
        header.putInt(payload.length);
        out.write(header.array());
        out.write(payload);
        out.flush();
    }

    private static byte[] readPacket(DataInputStream in, int expectedType) throws IOException {
        byte[] hdr = new byte[6];
        in.readFully(hdr);
        ByteBuffer bb = ByteBuffer.wrap(hdr).order(ByteOrder.BIG_ENDIAN);
        int version = bb.get() & 0xFF;
        int type = bb.get() & 0xFF;
        int len = bb.getInt();
        if (version != PACKET_VERSION) {
            throw new IOException("Unsupported pairing packet version: " + version);
        }
        if (type != expectedType) {
            throw new IOException("Unexpected pairing packet type: " + type + " (expected " + expectedType + ")");
        }
        if (len <= 0 || len > MAX_PAYLOAD_SIZE) {
            throw new IOException("Invalid pairing payload length: " + len);
        }
        byte[] payload = new byte[len];
        in.readFully(payload);
        return payload;
    }

    private static byte[] gcmEncrypt(SecretKeySpec key, long seq, byte[] plain) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, seqNonce(seq)));
        return cipher.doFinal(plain);
    }

    private static byte[] gcmDecrypt(SecretKeySpec key, long seq, byte[] ciphertext) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, seqNonce(seq)));
        return cipher.doFinal(ciphertext);
    }

    // Matches AOSP aes_128_gcm.cpp: memcpy(nonce.data(), &seq_, sizeof(seq_)) on little-endian CPU.
    private static byte[] seqNonce(long seq) {
        byte[] nonce = new byte[12];
        for (int i = 0; i < 8; i++) {
            nonce[i] = (byte) (seq & 0xFF);
            seq >>>= 8;
        }
        return nonce;
    }

    static byte[] hkdfSha256(byte[] ikm, byte[] info, int outLen) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(new byte[32], "HmacSHA256")); // empty salt = 32 zero bytes per RFC 5869
        byte[] prk = mac.doFinal(ikm);

        mac.init(new SecretKeySpec(prk, "HmacSHA256"));
        mac.update(info);
        mac.update((byte) 1);
        byte[] t1 = mac.doFinal();
        return Arrays.copyOf(t1, outLen);
    }
}

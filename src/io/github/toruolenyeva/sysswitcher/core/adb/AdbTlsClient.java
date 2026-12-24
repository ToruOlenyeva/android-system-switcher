package io.github.toruolenyeva.sysswitcher.core.adb;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;

/**
 * Minimal pure-Java ADB over TLS 1.3 client supporting CNXN -> STLS upgrade -> OPEN/WRTE shell commands.
 */
public final class AdbTlsClient {

    private static final int A_CNXN = 0x4E584E43;
    private static final int A_STLS = 0x534C5453;
    private static final int A_OPEN = 0x4E45504F;
    private static final int A_OKAY = 0x59414B4F;
    private static final int A_WRTE = 0x45545257;
    private static final int A_CLSE = 0x45534C43;
    private static final int A_AUTH = 0x48545541;

    private static final int A_VERSION = 0x01000001;
    private static final int A_STLS_VERSION = 0x01000000;
    private static final int MAX_DATA = 1024 * 1024;
    private static final byte[] BANNER = "host::features=shell_v2,cmd\0".getBytes(StandardCharsets.UTF_8);

    private AdbTlsClient() {
    }

    public static String execShell(String host, int port, AdbKeyPair keyPair, String command) throws Exception {
        SSLContext sslCtx = keyPair.createSslContext();
        try (Socket raw = new Socket()) {
            raw.connect(new InetSocketAddress(host, port), 6000);
            raw.setSoTimeout(10000);

            DataInputStream rawIn = new DataInputStream(raw.getInputStream());
            OutputStream rawOut = raw.getOutputStream();

            writePacket(rawOut, A_CNXN, A_VERSION, MAX_DATA, BANNER);
            Packet first = readPacket(rawIn);

            Socket activeSocket = raw;
            DataInputStream in = rawIn;
            OutputStream out = rawOut;
            SSLSocket tlsSocket = null;

            if (first.command == A_STLS) {
                writePacket(rawOut, A_STLS, A_STLS_VERSION, 0, new byte[0]);
                tlsSocket = (SSLSocket) sslCtx.getSocketFactory().createSocket(raw, host, port, true);
                tlsSocket.setUseClientMode(true);
                tlsSocket.setEnabledProtocols(new String[]{"TLSv1.3", "TLSv1.2"});
                tlsSocket.startHandshake();
                activeSocket = tlsSocket;
                in = new DataInputStream(tlsSocket.getInputStream());
                out = tlsSocket.getOutputStream();
                Packet cnxn = readPacket(in);
                if (cnxn.command != A_CNXN) {
                    throw new IOException("Expected A_CNXN after STLS, got 0x" + Integer.toHexString(cnxn.command));
                }
            } else if (first.command == A_AUTH) {
                throw new IOException("Device requested legacy A_AUTH instead of TLS (pair first)");
            } else if (first.command != A_CNXN) {
                throw new IOException("Unexpected ADB handshake command: 0x" + Integer.toHexString(first.command));
            }

            try {
                int localId = 1;
                byte[] openPayload = ("shell:" + command + "\0").getBytes(StandardCharsets.UTF_8);
                writePacket(out, A_OPEN, localId, 0, openPayload);

                ByteArrayOutputStream result = new ByteArrayOutputStream();
                int remoteId = -1;
                long deadline = System.currentTimeMillis() + 15000L;
                while (System.currentTimeMillis() < deadline) {
                    Packet pkt = readPacket(in);
                    if (pkt.command == A_OKAY) {
                        if (pkt.arg1 == localId) {
                            remoteId = pkt.arg0;
                        }
                    } else if (pkt.command == A_WRTE) {
                        if (pkt.arg1 == localId) {
                            if (remoteId == -1) remoteId = pkt.arg0;
                            if (pkt.payload.length > 0) {
                                result.write(pkt.payload);
                            }
                            writePacket(out, A_OKAY, localId, remoteId, new byte[0]);
                        }
                    } else if (pkt.command == A_CLSE) {
                        if (pkt.arg1 == localId || pkt.arg0 == remoteId) {
                            writePacket(out, A_CLSE, localId, remoteId == -1 ? pkt.arg0 : remoteId, new byte[0]);
                            break;
                        }
                    }
                }
                return new String(result.toByteArray(), StandardCharsets.UTF_8).trim();
            } finally {
                if (tlsSocket != null) {
                    try {
                        tlsSocket.close();
                    } catch (IOException ignored) {
                    }
                } else {
                    activeSocket.close();
                }
            }
        }
    }

    private static void writePacket(OutputStream out, int command, int arg0, int arg1, byte[] payload)
            throws IOException {
        int check = 0;
        for (byte b : payload) {
            check += (b & 0xFF);
        }
        ByteBuffer hdr = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN);
        hdr.putInt(command);
        hdr.putInt(arg0);
        hdr.putInt(arg1);
        hdr.putInt(payload.length);
        hdr.putInt(check);
        hdr.putInt(command ^ 0xFFFFFFFF);
        out.write(hdr.array());
        if (payload.length > 0) {
            out.write(payload);
        }
        out.flush();
    }

    private static Packet readPacket(DataInputStream in) throws IOException {
        byte[] hdrBytes = new byte[24];
        in.readFully(hdrBytes);
        ByteBuffer hdr = ByteBuffer.wrap(hdrBytes).order(ByteOrder.LITTLE_ENDIAN);
        int cmd = hdr.getInt();
        int arg0 = hdr.getInt();
        int arg1 = hdr.getInt();
        int len = hdr.getInt();
        hdr.getInt(); // checksum
        int magic = hdr.getInt();
        if (magic != (cmd ^ 0xFFFFFFFF)) {
            throw new IOException("Invalid ADB header magic for cmd 0x" + Integer.toHexString(cmd));
        }
        if (len < 0 || len > MAX_DATA) {
            throw new IOException("Invalid ADB payload size: " + len);
        }
        byte[] payload = new byte[len];
        if (len > 0) {
            in.readFully(payload);
        }
        return new Packet(cmd, arg0, arg1, payload);
    }

    private static final class Packet {
        final int command;
        final int arg0;
        final int arg1;
        final byte[] payload;

        Packet(int command, int arg0, int arg1, byte[] payload) {
            this.command = command;
            this.arg0 = arg0;
            this.arg1 = arg1;
            this.payload = payload;
        }
    }
}

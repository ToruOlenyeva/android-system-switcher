package io.github.toruolenyeva.sysswitcher.core.adb;

import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.os.Handler;
import android.os.Looper;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Discovers local Android 11+ Wireless Debugging mDNS pairing and connect ports via NsdManager.
 */
public final class AdbMdnsDiscovery {

    public static final String SERVICE_PAIRING = "_adb-tls-pairing._tcp.";
    public static final String SERVICE_CONNECT = "_adb-tls-connect._tcp.";

    public interface Listener {
        void onStateChanged(Endpoint pairing, Endpoint connect);
    }

    public static final class Endpoint {
        public final String host;
        public final int port;

        public Endpoint(String host, int port) {
            this.host = host;
            this.port = port;
        }

        @Override
        public String toString() {
            return host + ":" + port;
        }
    }

    private final NsdManager nsd;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Listener listener;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean resolving = new AtomicBoolean(false);

    private volatile Endpoint pairingEndpoint;
    private volatile Endpoint connectEndpoint;
    private NsdManager.DiscoveryListener pairingListener;
    private NsdManager.DiscoveryListener connectListener;

    public AdbMdnsDiscovery(Context ctx, Listener listener) {
        this.nsd = (NsdManager) ctx.getApplicationContext().getSystemService(Context.NSD_SERVICE);
        this.listener = listener;
    }

    public Endpoint getPairingEndpoint() {
        return pairingEndpoint;
    }

    public Endpoint getConnectEndpoint() {
        return connectEndpoint;
    }

    public void start() {
        if (nsd == null || !running.compareAndSet(false, true)) return;
        pairingListener = makeDiscoveryListener(true);
        connectListener = makeDiscoveryListener(false);
        try {
            nsd.discoverServices(SERVICE_PAIRING, NsdManager.PROTOCOL_DNS_SD, pairingListener);
        } catch (Exception ignored) {
        }
        try {
            nsd.discoverServices(SERVICE_CONNECT, NsdManager.PROTOCOL_DNS_SD, connectListener);
        } catch (Exception ignored) {
        }
    }

    public void stop() {
        if (nsd == null || !running.compareAndSet(true, false)) return;
        if (pairingListener != null) {
            try {
                nsd.stopServiceDiscovery(pairingListener);
            } catch (Exception ignored) {
            }
            pairingListener = null;
        }
        if (connectListener != null) {
            try {
                nsd.stopServiceDiscovery(connectListener);
            } catch (Exception ignored) {
            }
            connectListener = null;
        }
    }

    private NsdManager.DiscoveryListener makeDiscoveryListener(boolean isPairing) {
        return new NsdManager.DiscoveryListener() {
            @Override
            public void onDiscoveryStarted(String regType) {
            }

            @Override
            public void onServiceFound(NsdServiceInfo serviceInfo) {
                if (!running.get()) return;
                resolve(serviceInfo, isPairing);
            }

            @Override
            public void onServiceLost(NsdServiceInfo serviceInfo) {
                if (isPairing) {
                    pairingEndpoint = null;
                } else {
                    connectEndpoint = null;
                }
                notifyListener();
            }

            @Override
            public void onDiscoveryStopped(String serviceType) {
            }

            @Override
            public void onStartDiscoveryFailed(String serviceType, int errorCode) {
            }

            @Override
            public void onStopDiscoveryFailed(String serviceType, int errorCode) {
            }
        };
    }

    @SuppressWarnings("deprecation")
    private void resolve(NsdServiceInfo info, boolean isPairing) {
        if (!resolving.compareAndSet(false, true)) {
            mainHandler.postDelayed(() -> {
                if (running.get()) resolve(info, isPairing);
            }, 350);
            return;
        }
        try {
            nsd.resolveService(info, new NsdManager.ResolveListener() {
                @Override
                public void onResolveFailed(NsdServiceInfo serviceInfo, int errorCode) {
                    resolving.set(false);
                }

                @Override
                public void onServiceResolved(NsdServiceInfo serviceInfo) {
                    resolving.set(false);
                    InetAddress addr = serviceInfo.getHost();
                    String host = (addr instanceof Inet4Address) ? addr.getHostAddress() : "127.0.0.1";
                    Endpoint ep = new Endpoint(host != null ? host : "127.0.0.1", serviceInfo.getPort());
                    if (isPairing) {
                        pairingEndpoint = ep;
                    } else {
                        connectEndpoint = ep;
                    }
                    notifyListener();
                }
            });
        } catch (Exception e) {
            resolving.set(false);
        }
    }

    private void notifyListener() {
        if (listener == null) return;
        mainHandler.post(() -> listener.onStateChanged(pairingEndpoint, connectEndpoint));
    }
}

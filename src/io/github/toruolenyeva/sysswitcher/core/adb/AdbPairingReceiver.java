package io.github.toruolenyeva.sysswitcher.core.adb;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Person;
import android.app.RemoteInput;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Bundle;

import io.github.toruolenyeva.sysswitcher.R;
import io.github.toruolenyeva.sysswitcher.Strings;
import io.github.toruolenyeva.sysswitcher.core.settings.SystemSettingsHelper;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Posts a MessagingStyle pairing notification with the app icon (eliminating the default letter
 * monogram) so HyperOS 4 keeps the right-side expand chevron for zero-long-press RemoteInput reply
 * without stealing Activity focus from WirelessDebuggingFragment.
 */
public final class AdbPairingReceiver extends BroadcastReceiver {

    public static final String ACTION_SUBMIT_CODE = "io.github.toruolenyeva.sysswitcher.ACTION_ADB_PAIR_CODE";
    public static final String ACTION_ADB_UPDATED = "io.github.toruolenyeva.sysswitcher.ACTION_ADB_UPDATED";
    public static final String EXTRA_LAST_RESULT = "last_result";
    public static final String KEY_PAIRING_INPUT = "pairing_code_input";

    private static final String CHANNEL_ID = "adb_pairing_msg_v4";
    private static final int NOTIF_ID = 2001;
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();

    public static void showPairingNotification(Context ctx, Strings s, String discoveredHint) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        ensureChannel(nm, s);

        Intent replyIntent = new Intent(ctx, AdbPairingReceiver.class);
        replyIntent.setAction(ACTION_SUBMIT_CODE);
        int replyFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 31) {
            replyFlags |= PendingIntent.FLAG_MUTABLE;
        }
        PendingIntent replyPi = PendingIntent.getBroadcast(ctx, 1, replyIntent, replyFlags);

        RemoteInput ri = new RemoteInput.Builder(KEY_PAIRING_INPUT)
                .setLabel(s.notifInputHint())
                .build();

        Notification.Action.Builder actionBuilder = new Notification.Action.Builder(
                android.R.drawable.ic_menu_edit, s.notifActionSubmit(), replyPi)
                .addRemoteInput(ri)
                .setAllowGeneratedReplies(false)
                .setSemanticAction(Notification.Action.SEMANTIC_ACTION_REPLY);

        String body = discoveredHint != null && !discoveredHint.isEmpty()
                ? s.notifPairingBodyWithPort(discoveredHint)
                : s.notifPairingBody();

        Person sender = new Person.Builder()
                .setName(s.notifPairingTitle())
                .setIcon(Icon.createWithResource(ctx, R.drawable.ic_launcher))
                .build();
        Notification.MessagingStyle style = new Notification.MessagingStyle(sender)
                .addMessage(body, System.currentTimeMillis(), sender);

        Notification notif = new Notification.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
                .setCategory(Notification.CATEGORY_MESSAGE)
                .setContentTitle(s.notifPairingTitle())
                .setContentText(body)
                .setStyle(style)
                .addAction(actionBuilder.build())
                .setAutoCancel(false)
                .setOngoing(false)
                .build();
        nm.notify(NOTIF_ID, notif);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !ACTION_SUBMIT_CODE.equals(intent.getAction())) return;
        Bundle results = RemoteInput.getResultsFromIntent(intent);
        if (results == null) return;
        CharSequence raw = results.getCharSequence(KEY_PAIRING_INPUT);
        if (raw == null) return;
        final String input = raw.toString().trim();
        final Context appCtx = context.getApplicationContext();
        final Strings s = Strings.load(appCtx);
        final PendingResult pr = goAsync();

        postStatus(appCtx, s.notifPairingTitle(), s.notifWorking(), false);

        EXEC.execute(() -> {
            String outcome;
            try {
                int explicitPort = -1;
                String code = input;
                if (input.contains(":")) {
                    String[] parts = input.split(":", 2);
                    explicitPort = Integer.parseInt(parts[0].trim());
                    code = parts[1].trim();
                }

                AdbMdnsDiscovery.Endpoint[] eps = waitForEndpoints(appCtx, explicitPort > 0, 5000);
                AdbMdnsDiscovery.Endpoint pairEp = explicitPort > 0
                        ? new AdbMdnsDiscovery.Endpoint("127.0.0.1", explicitPort)
                        : eps[0];
                if (pairEp == null) {
                    outcome = s.adbErrNoPairingPort();
                } else {
                    AdbKeyPair kp = AdbKeyPair.loadOrCreate(appCtx);
                    AdbPairingClient.pair("127.0.0.1", pairEp.port, code, kp);

                    AdbMdnsDiscovery.Endpoint connEp = eps[1];
                    if (connEp == null) {
                        connEp = waitForEndpoints(appCtx, true, 4000)[1];
                    }
                    if (connEp != null) {
                        String cmd = "pm grant " + appCtx.getPackageName() + " " + SystemSettingsHelper.PERM_WRITE_SECURE;
                        String out = AdbTlsClient.execShell("127.0.0.1", connEp.port, kp, cmd);
                        outcome = s.adbPairAndGrantOk(pairEp.port, connEp.port, out);
                    } else {
                        outcome = s.adbPairOnlyOk(pairEp.port);
                    }
                }
            } catch (Exception e) {
                outcome = s.adbActionFailed(e.getClass().getSimpleName() + ": " + e.getMessage());
            }

            postStatus(appCtx, s.notifPairingTitle(), outcome, true);
            Intent refresh = new Intent(ACTION_ADB_UPDATED);
            refresh.setPackage(appCtx.getPackageName());
            refresh.putExtra(EXTRA_LAST_RESULT, outcome);
            appCtx.sendBroadcast(refresh);
            pr.finish();
        });
    }

    private static AdbMdnsDiscovery.Endpoint[] waitForEndpoints(Context ctx, boolean onlyConnect, long timeoutMs) {
        AtomicReference<AdbMdnsDiscovery.Endpoint> pairRef = new AtomicReference<>();
        AtomicReference<AdbMdnsDiscovery.Endpoint> connRef = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        AdbMdnsDiscovery mdns = new AdbMdnsDiscovery(ctx, (p, c) -> {
            if (p != null) pairRef.set(p);
            if (c != null) connRef.set(c);
            if ((onlyConnect && c != null) || (!onlyConnect && p != null && c != null)) {
                latch.countDown();
            }
        });
        mdns.start();
        try {
            latch.await(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException ignored) {
        } finally {
            mdns.stop();
        }
        return new AdbMdnsDiscovery.Endpoint[]{pairRef.get(), connRef.get()};
    }

    private static void postStatus(Context ctx, String title, String msg, boolean autoCancel) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        ensureChannel(nm, Strings.load(ctx));
        Notification n = new Notification.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle(title)
                .setContentText(msg)
                .setStyle(new Notification.BigTextStyle().bigText(msg))
                .setAutoCancel(autoCancel)
                .build();
        nm.notify(NOTIF_ID, n);
    }

    private static void ensureChannel(NotificationManager nm, Strings s) {
        NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID, s.notifChannelName(), NotificationManager.IMPORTANCE_HIGH);
        nm.createNotificationChannel(ch);
    }
}

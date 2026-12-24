package io.github.toruolenyeva.sysswitcher.ui;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import io.github.toruolenyeva.sysswitcher.Strings;
import io.github.toruolenyeva.sysswitcher.UiKit;
import io.github.toruolenyeva.sysswitcher.core.adb.AdbKeyPair;
import io.github.toruolenyeva.sysswitcher.core.adb.AdbMdnsDiscovery;
import io.github.toruolenyeva.sysswitcher.core.adb.AdbPairingClient;
import io.github.toruolenyeva.sysswitcher.core.adb.AdbPairingReceiver;
import io.github.toruolenyeva.sysswitcher.core.adb.AdbTlsClient;
import io.github.toruolenyeva.sysswitcher.core.settings.SystemSettingsHelper;
import io.github.toruolenyeva.sysswitcher.modules.assistant.AssistantStore;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Minimal-text UI panel for Built-in Local Wireless ADB (pairing + arbitrary Shell console).
 */
public final class AdbPanel {

    public interface Host {
        void onStateMutated(String toastMsg);
        void onCopyText(String label, String text, String toastMsg);
        void onLogUpdated();
        void onRequestNotifPermission();
    }

    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();

    private final Activity activity;
    private final Host host;
    private volatile AdbMdnsDiscovery.Endpoint pairingEp;
    private volatile AdbMdnsDiscovery.Endpoint connectEp;
    private volatile boolean busy;
    private String lastLog = "";
    private String manualPairPort = "";
    private String manualPairCode = "";
    private String manualConnectPort = "";
    private String customCmdText = "";
    private boolean advancedExpanded;

    public AdbPanel(Activity activity, Host host) {
        this.activity = activity;
        this.host = host;
    }

    public void updateEndpoints(AdbMdnsDiscovery.Endpoint pairing, AdbMdnsDiscovery.Endpoint connect) {
        this.pairingEp = pairing;
        this.connectEp = connect;
    }

    public void appendLog(String line) {
        this.lastLog = line != null ? line : "";
    }

    public void runAssistantRoleRepairAsync(Strings s, String assistantPkg, boolean isXiaomi) {
        final String cmd = AssistantStore.buildPowerKeyRepairCommand(assistantPkg, isXiaomi);
        runShellAsync(s, cmd, isXiaomi ? s.adbRepairPowerDone() : s.adbSyncRoleDone());
    }

    public void render(LinearLayout container, UiKit ui, Strings s, boolean isXiaomi, boolean detailedMode) {
        addPairingCard(container, ui, s, detailedMode);
        addShellCard(container, ui, s, isXiaomi, detailedMode);
        addAdvancedCollapsible(container, ui, s);
    }

    private void addPairingCard(LinearLayout container, UiKit ui, Strings s, boolean detailedMode) {
        LinearLayout card = ui.makeCard(ui.cCard, ui.cBorder);

        LinearLayout statusRow = new LinearLayout(activity);
        statusRow.setOrientation(LinearLayout.HORIZONTAL);
        statusRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(activity);
        title.setText(s.adbCardTitle());
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(ui.cText);
        statusRow.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        boolean online = connectEp != null || pairingEp != null;
        String badgeText = connectEp != null
                ? s.adbConnectedBadge(connectEp.port)
                : (pairingEp != null ? s.adbPairingBadge(pairingEp.port) : s.adbOfflineBadge());
        TextView badge = new TextView(activity);
        badge.setText(badgeText);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setTextColor(online ? ui.cSuccessText : ui.cSubtext);
        badge.setPadding(ui.dp(9), ui.dp(4), ui.dp(9), ui.dp(4));
        badge.setBackground(ui.roundRect(online ? ui.cSuccessBg : ui.cCardAlt, 0, ui.dp(12)));
        statusRow.addView(badge, ui.wrapParams());
        card.addView(statusRow, ui.marginBottom(ui.dp(detailedMode ? 8 : 12)));

        if (detailedMode) {
            TextView guide = new TextView(activity);
            guide.setText(s.adbPairingDetailedGuide());
            guide.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            guide.setTextColor(ui.cSubtext);
            guide.setLineSpacing(ui.dp(3), 1f);
            card.addView(guide, ui.marginBottom(ui.dp(10)));
        }

        LinearLayout topBtnRow = new LinearLayout(activity);
        topBtnRow.setOrientation(LinearLayout.HORIZONTAL);

        TextView openDevBtn = ui.makeActionChip(s.adbOpenWirelessBtn(), ui.cAccent, Color.WHITE);
        openDevBtn.setOnClickListener(v -> openWirelessDebuggingSettings(s));
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp1.rightMargin = ui.dp(8);
        topBtnRow.addView(openDevBtn, lp1);

        TextView notifBtn = ui.makeActionChip(s.adbNotifBtn(), ui.cCardAlt, ui.cText);
        notifBtn.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 33
                    && activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                host.onRequestNotifPermission();
                return;
            }
            String hint = pairingEp != null ? String.valueOf(pairingEp.port) : null;
            AdbPairingReceiver.showPairingNotification(activity, s, hint);
            host.onStateMutated(s.adbNotifSentToast());
        });
        topBtnRow.addView(notifBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(topBtnRow, ui.marginBottom(ui.dp(10)));

        LinearLayout pairRow = new LinearLayout(activity);
        pairRow.setOrientation(LinearLayout.HORIZONTAL);

        final EditText portInput = makeInput(ui, s.adbPortShortHint(pairingEp != null ? pairingEp.port : 0), true);
        portInput.setText(manualPairPort);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.34f);
        plp.rightMargin = ui.dp(6);
        pairRow.addView(portInput, plp);

        final EditText codeInput = makeInput(ui, s.adbCodeHint(), true);
        codeInput.setText(manualPairCode);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.38f);
        clp.rightMargin = ui.dp(6);
        pairRow.addView(codeInput, clp);

        TextView pairBtn = ui.makeActionChip(busy ? "..." : s.adbPairShortBtn(), ui.cAccent, Color.WHITE);
        pairBtn.setEnabled(!busy);
        pairBtn.setOnClickListener(v -> {
            manualPairPort = portInput.getText().toString().trim();
            manualPairCode = codeInput.getText().toString().trim();
            if (manualPairCode.isEmpty()) {
                host.onStateMutated(s.adbNeedCodeToast());
                return;
            }
            int port;
            if (!manualPairPort.isEmpty()) {
                try {
                    port = Integer.parseInt(manualPairPort);
                } catch (NumberFormatException e) {
                    host.onStateMutated(s.adbInvalidPortToast());
                    return;
                }
            } else if (pairingEp != null) {
                port = pairingEp.port;
            } else {
                host.onStateMutated(s.adbErrNoPairingPort());
                return;
            }
            runPairAsync(s, port, manualPairCode);
        });
        pairRow.addView(pairBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.28f));
        card.addView(pairRow);

        container.addView(card, ui.marginBottom(ui.dp(14)));
    }

    private void addShellCard(LinearLayout container, UiKit ui, Strings s, boolean isXiaomi, boolean detailedMode) {
        ui.addSectionHeader(container, s.adbShellTitle(), null);
        if (detailedMode) {
            TextView desc = new TextView(activity);
            desc.setText(s.adbShellDetailedDesc());
            desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            desc.setTextColor(ui.cSubtext);
            desc.setPadding(ui.dp(4), 0, ui.dp(4), ui.dp(6));
            container.addView(desc);
        }
        LinearLayout card = ui.makeCard(ui.cCard, ui.cBorder);

        final String grantCmd = "pm grant " + activity.getPackageName() + " " + SystemSettingsHelper.PERM_WRITE_SECURE;
        LinearLayout quickRow = new LinearLayout(activity);
        quickRow.setOrientation(LinearLayout.HORIZONTAL);

        TextView grantBtn = ui.makeActionChip(s.adbQuickGrantBtn(), ui.cSuccessText, Color.WHITE);
        grantBtn.setEnabled(!busy);
        grantBtn.setOnClickListener(v -> runShellAsync(s, grantCmd, s.adbSelfGrantDone()));
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp1.rightMargin = ui.dp(6);
        quickRow.addView(grantBtn, lp1);

        TextView roleBtn = ui.makeActionChip(isXiaomi ? s.adbQuickPowerBtn() : s.adbSyncRoleBtn(), ui.cCardAlt, ui.cText);
        roleBtn.setEnabled(!busy);
        roleBtn.setOnClickListener(v -> {
            AssistantStore.AssistantSnapshot snap = new AssistantStore(activity).loadSnapshot();
            String pkg = snap.voiceInteractionCn != null ? snap.voiceInteractionCn.getPackageName() : null;
            runAssistantRoleRepairAsync(s, pkg, isXiaomi);
        });
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp2.rightMargin = ui.dp(6);
        quickRow.addView(roleBtn, lp2);

        TextView idBtn = ui.makeActionChip("id", ui.cCardAlt, ui.cText);
        idBtn.setEnabled(!busy);
        idBtn.setOnClickListener(v -> runShellAsync(s, "id", s.adbTestShellDone()));
        quickRow.addView(idBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.55f));
        card.addView(quickRow, ui.marginBottom(ui.dp(10)));

        LinearLayout cmdRow = new LinearLayout(activity);
        cmdRow.setOrientation(LinearLayout.HORIZONTAL);

        final EditText cmdInput = makeInput(ui, s.adbCustomCmdHint(), false);
        cmdInput.setText(customCmdText);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ilp.rightMargin = ui.dp(8);
        cmdRow.addView(cmdInput, ilp);

        TextView runBtn = ui.makeActionChip(busy ? "..." : s.adbRunBtn(), ui.cAccent, Color.WHITE);
        runBtn.setEnabled(!busy);
        runBtn.setOnClickListener(v -> {
            customCmdText = cmdInput.getText().toString().trim();
            if (customCmdText.isEmpty()) {
                host.onStateMutated(s.adbNeedCmdToast());
                return;
            }
            runShellAsync(s, customCmdText, "$ " + customCmdText);
        });
        cmdRow.addView(runBtn, ui.wrapParams());
        card.addView(cmdRow);

        if (!lastLog.isEmpty()) {
            LinearLayout outBox = new LinearLayout(activity);
            outBox.setOrientation(LinearLayout.VERTICAL);
            outBox.setPadding(ui.dp(10), ui.dp(10), ui.dp(10), ui.dp(10));
            outBox.setBackground(ui.roundRect(ui.cCardAlt, ui.cBorder, ui.dp(10)));

            TextView mono = new TextView(activity);
            mono.setText(lastLog);
            mono.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            mono.setTypeface(Typeface.MONOSPACE);
            mono.setTextColor(ui.cText);
            mono.setTextIsSelectable(true);
            outBox.addView(mono, ui.marginBottom(ui.dp(8)));

            LinearLayout actRow = new LinearLayout(activity);
            actRow.setOrientation(LinearLayout.HORIZONTAL);
            TextView copyOut = ui.makePill(s.copyShortBtn(), ui.cCard, ui.cBorder, ui.cText);
            copyOut.setClickable(true);
            copyOut.setOnClickListener(v -> host.onCopyText("Shell Output", lastLog, s.configCopiedToast()));
            LinearLayout.LayoutParams c1 = ui.wrapParams();
            c1.rightMargin = ui.dp(8);
            actRow.addView(copyOut, c1);

            TextView clearOut = ui.makePill(s.clearShortBtn(), ui.cCard, ui.cBorder, ui.cSubtext);
            clearOut.setClickable(true);
            clearOut.setOnClickListener(v -> {
                lastLog = "";
                host.onLogUpdated();
            });
            actRow.addView(clearOut, ui.wrapParams());
            outBox.addView(actRow);

            LinearLayout.LayoutParams olp = ui.marginBottom(0);
            olp.topMargin = ui.dp(10);
            card.addView(outBox, olp);
        }

        container.addView(card, ui.marginBottom(ui.dp(12)));
    }

    private void addAdvancedCollapsible(LinearLayout container, UiKit ui, Strings s) {
        LinearLayout card = ui.makeCard(ui.cCard, ui.cBorder);

        final LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setVisibility(advancedExpanded ? View.VISIBLE : View.GONE);

        final EditText connPortInput = makeInput(ui, s.adbConnectPortHint(connectEp != null ? connectEp.port : 0), true);
        connPortInput.setText(manualConnectPort);
        LinearLayout.LayoutParams clp = ui.marginBottom(ui.dp(10));
        clp.topMargin = ui.dp(10);
        body.addView(connPortInput, clp);

        TextView savePort = ui.makeActionChip(s.adbSavePortBtn(), ui.cCardAlt, ui.cText);
        savePort.setOnClickListener(v -> {
            manualConnectPort = connPortInput.getText().toString().trim();
            host.onStateMutated(manualConnectPort.isEmpty() ? s.adbPortClearedToast() : s.adbPortSavedToast(manualConnectPort));
        });
        body.addView(savePort, ui.marginBottom(ui.dp(10)));

        final String adbCmd = "adb shell pm grant " + activity.getPackageName() + " " + SystemSettingsHelper.PERM_WRITE_SECURE;
        TextView cmd = new TextView(activity);
        cmd.setText(adbCmd);
        cmd.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        cmd.setTypeface(Typeface.MONOSPACE);
        cmd.setTextColor(ui.cSubtext);
        cmd.setTextIsSelectable(true);
        cmd.setPadding(0, 0, 0, ui.dp(8));
        body.addView(cmd);

        TextView copyBtn = ui.makeActionChip(s.copyPcCmdBtn(), ui.cCardAlt, ui.cText);
        copyBtn.setOnClickListener(v -> host.onCopyText("ADB Grant", adbCmd, s.adbCmdCopiedToast()));
        body.addView(copyBtn, ui.wrapParams());

        final TextView toggle = ui.makeFoldHeader((advancedExpanded ? "▼ " : "▶ ") + s.adbAdvancedTitle());
        toggle.setOnClickListener(v -> {
            advancedExpanded = !advancedExpanded;
            toggle.setText((advancedExpanded ? "▼ " : "▶ ") + s.adbAdvancedTitle());
            ui.animateExpandCollapse(body, advancedExpanded);
        });
        card.addView(toggle);
        card.addView(body);
        container.addView(card, ui.marginBottom(ui.dp(8)));
    }

    private void runPairAsync(Strings s, int pairPort, String code) {
        busy = true;
        lastLog = s.notifWorking();
        host.onLogUpdated();
        EXEC.execute(() -> {
            String msg;
            try {
                AdbKeyPair kp = AdbKeyPair.loadOrCreate(activity);
                AdbPairingClient.pair("127.0.0.1", pairPort, code, kp);
                int targetConnectPort = resolveConnectPort();
                if (targetConnectPort > 0) {
                    String cmd = "pm grant " + activity.getPackageName() + " " + SystemSettingsHelper.PERM_WRITE_SECURE;
                    String out = AdbTlsClient.execShell("127.0.0.1", targetConnectPort, kp, cmd);
                    msg = s.adbPairAndGrantOk(pairPort, targetConnectPort, out);
                } else {
                    msg = s.adbPairOnlyOk(pairPort);
                }
            } catch (Exception e) {
                msg = s.adbActionFailed(e.getClass().getSimpleName() + ": " + e.getMessage());
            }
            final String done = msg;
            activity.runOnUiThread(() -> {
                busy = false;
                lastLog = done;
                host.onStateMutated(done);
            });
        });
    }

    private int resolveConnectPort() {
        if (!manualConnectPort.isEmpty()) {
            try {
                return Integer.parseInt(manualConnectPort);
            } catch (NumberFormatException ignored) {
                return -1;
            }
        }
        return connectEp != null ? connectEp.port : -1;
    }

    private void runShellAsync(Strings s, String command, String okPrefix) {
        final int targetPort;
        if (!manualConnectPort.isEmpty()) {
            try {
                targetPort = Integer.parseInt(manualConnectPort);
            } catch (NumberFormatException e) {
                lastLog = s.adbInvalidPortToast();
                host.onStateMutated(lastLog);
                return;
            }
        } else if (connectEp != null) {
            targetPort = connectEp.port;
        } else {
            lastLog = s.adbErrNoConnectPort();
            host.onStateMutated(lastLog);
            return;
        }
        busy = true;
        lastLog = s.notifWorking();
        host.onLogUpdated();
        EXEC.execute(() -> {
            String msg;
            try {
                AdbKeyPair kp = AdbKeyPair.loadOrCreate(activity);
                String out = AdbTlsClient.execShell("127.0.0.1", targetPort, kp, command);
                msg = okPrefix + (out.isEmpty() ? "\n(exit ok)" : ("\n" + out));
            } catch (Exception e) {
                msg = s.adbActionFailed(e.getClass().getSimpleName() + ": " + e.getMessage());
            }
            final String done = msg;
            activity.runOnUiThread(() -> {
                busy = false;
                lastLog = done;
                host.onStateMutated(done);
            });
        });
    }

    private EditText makeInput(UiKit ui, String hint, boolean numeric) {
        EditText et = new EditText(activity);
        et.setHint(hint);
        et.setInputType(numeric ? InputType.TYPE_CLASS_NUMBER
                : (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS));
        et.setSingleLine(true);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        et.setTypeface(Typeface.MONOSPACE);
        et.setTextColor(ui.cText);
        et.setHintTextColor(ui.cSubtext);
        et.setPadding(ui.dp(10), ui.dp(10), ui.dp(10), ui.dp(10));
        et.setBackground(ui.roundRect(ui.cCardAlt, ui.cBorder, ui.dp(10)));
        return et;
    }

    private void openWirelessDebuggingSettings(Strings s) {
        try {
            Intent direct = new Intent("android.settings.WIRELESS_DEBUGGING_SETTINGS");
            if (direct.resolveActivity(activity.getPackageManager()) != null) {
                UiKit.launchSettingsNewTask(activity, direct);
                return;
            }
        } catch (Exception ignored) {
        }
        try {
            Intent dev = new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS);
            Bundle args = new Bundle();
            args.putString(":settings:fragment_args_key", "toggle_adb_wireless");
            dev.putExtra(":settings:fragment_args_key", "toggle_adb_wireless");
            dev.putExtra(":settings:show_fragment_args", args);
            UiKit.launchSettingsNewTask(activity, dev);
        } catch (Exception e) {
            host.onStateMutated(s.pickerFailedToast(e.getClass().getSimpleName()));
        }
    }
}

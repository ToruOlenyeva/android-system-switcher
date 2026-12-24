package io.github.toruolenyeva.sysswitcher.modules.assistant;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import io.github.toruolenyeva.sysswitcher.Strings;
import io.github.toruolenyeva.sysswitcher.UiKit;
import io.github.toruolenyeva.sysswitcher.core.settings.SystemSettingsHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Cross-brand Digital Assistant panel supporting Compact/Detailed mode, unified package-name
 * subtitles, smooth in-place fold animations, and direct Help & FAQ access.
 */
public final class AssistantPanel {

    public interface Host {
        void onStateMutated(String toastMsg);
        void onCopyText(String label, String text, String toastMsg);
        void onRequestAssistantRoleRepair(String assistantPkg, boolean isXiaomi);
    }

    private final Activity activity;
    private final AssistantStore store;
    private final Host host;
    private boolean recExpanded;
    private boolean advancedExpanded;

    public AssistantPanel(Activity activity, AssistantStore store, Host host) {
        this.activity = activity;
        this.store = store;
        this.host = host;
    }

    public void render(LinearLayout container, UiKit ui, Strings s, boolean detailedMode) {
        final List<AssistantStore.AssistantItem> assistants = store.queryVoiceAssistants();
        final List<AssistantStore.AssistantItem> recs = store.queryRecognitionServices();
        final AssistantStore.AssistantSnapshot snap = store.loadSnapshot();

        if (snap.oneKeyCleanRisk) {
            addAntiWipeWarnCard(container, ui, s, snap, assistants, recs);
        }
        if (snap.powerKeyHijacked) {
            addPowerKeyWarnCard(container, ui, s, snap);
        }
        if (!snap.oneKeyCleanRisk && !snap.powerKeyHijacked && snap.voiceInteractionCn != null) {
            addCompactStatusRow(container, ui, s, snap);
        }

        addVoiceAssistantSection(container, ui, s, assistants, recs, snap, detailedMode);
        addQuickActionRow(container, ui, s, snap);
        addRecognitionCollapsible(container, ui, s, recs, snap, detailedMode);
        addAdvancedCollapsible(container, ui, s, snap);
    }

    private void addCompactStatusRow(
            LinearLayout container, UiKit ui, Strings s, AssistantStore.AssistantSnapshot snap) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        if (snap.isXiaomiDevice) {
            row.addView(makeStatusPill(ui, s.assistantAntiWipeOk()), wrapRight(ui, 8));
            row.addView(makeStatusPill(ui, s.powerKeyOkPill()), ui.wrapParams());
        } else {
            row.addView(makeStatusPill(ui, s.assistantGenericOk()), ui.wrapParams());
        }
        container.addView(row, ui.marginBottom(ui.dp(12)));
    }

    private TextView makeStatusPill(UiKit ui, String text) {
        TextView tv = new TextView(activity);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(ui.cSuccessText);
        tv.setPadding(ui.dp(10), ui.dp(5), ui.dp(10), ui.dp(5));
        tv.setBackground(ui.roundRect(ui.cSuccessBg, 0, ui.dp(20)));
        return tv;
    }

    private void addAntiWipeWarnCard(
            LinearLayout container,
            UiKit ui,
            Strings s,
            AssistantStore.AssistantSnapshot snap,
            List<AssistantStore.AssistantItem> assistants,
            List<AssistantStore.AssistantItem> recs) {

        LinearLayout card = ui.makeCard(ui.cWarnBg, ui.cWarnText);
        TextView title = new TextView(activity);
        title.setText(s.antiWipeWarnTitle());
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(ui.cWarnText);
        card.addView(title, ui.marginBottom(ui.dp(8)));

        TextView fixBtn = ui.makeActionChip(s.antiWipeFixBtn(), ui.cWarnText, Color.WHITE);
        fixBtn.setOnClickListener(v ->
                host.onStateMutated(store.fixAntiWipeRecognition(snap, assistants, recs, s).message));
        card.addView(fixBtn, ui.wrapParams());
        container.addView(card, ui.marginBottom(ui.dp(12)));
    }

    private void addPowerKeyWarnCard(
            LinearLayout container, UiKit ui, Strings s, AssistantStore.AssistantSnapshot snap) {
        LinearLayout card = ui.makeCard(ui.cDangerBg, ui.cDangerText);
        TextView title = new TextView(activity);
        title.setText(s.powerKeyHijackedTitle());
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(ui.cDangerText);
        card.addView(title, ui.marginBottom(ui.dp(8)));

        String pkg = snap.voiceInteractionCn != null ? snap.voiceInteractionCn.getPackageName() : null;
        TextView fixBtn = ui.makeActionChip(s.powerKeyRepairBtn(), ui.cDangerText, Color.WHITE);
        fixBtn.setOnClickListener(v -> host.onRequestAssistantRoleRepair(pkg, true));
        card.addView(fixBtn, ui.wrapParams());
        container.addView(card, ui.marginBottom(ui.dp(12)));
    }

    private void addVoiceAssistantSection(
            LinearLayout container,
            UiKit ui,
            Strings s,
            List<AssistantStore.AssistantItem> assistants,
            List<AssistantStore.AssistantItem> recs,
            AssistantStore.AssistantSnapshot snap,
            boolean detailedMode) {

        ui.addSectionHeader(container, s.assistantSectionTitle(), null);
        if (detailedMode) {
            addDescLine(container, ui, s.assistantDetailedDesc(snap.isXiaomiDevice));
        }
        LinearLayout card = ui.makeCard(ui.cCard, ui.cBorder);
        card.setPadding(0, ui.dp(4), 0, ui.dp(4));

        Set<String> dupPkgs = duplicatePackages(assistants);
        Set<String> dupLabels = duplicateLabels(assistants);
        ui.addRadioRow(card, null, s.noneTitle(), detailedMode ? s.assistantNoneSub() : null,
                snap.voiceInteractionCn == null, true, v ->
                        host.onStateMutated(store.selectAssistant(null, recs, s).message));

        for (AssistantStore.AssistantItem item : assistants) {
            boolean selected = snap.voiceInteractionCn != null && snap.voiceInteractionCn.equals(item.component);
            String sub = resolveSubtitle(item, detailedMode, dupPkgs, dupLabels);
            ui.addRadioRow(card, item.icon, item.label, sub, selected, false, v ->
                    host.onStateMutated(store.selectAssistant(item, recs, s).message));
        }
        container.addView(card, ui.marginBottom(ui.dp(12)));
    }

    private void addQuickActionRow(
            LinearLayout container, UiKit ui, Strings s, AssistantStore.AssistantSnapshot snap) {
        final String pkg = snap.voiceInteractionCn != null ? snap.voiceInteractionCn.getPackageName() : null;
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);

        TextView repairBtn = ui.makeActionChip(
                snap.isXiaomiDevice ? s.adbRepairPowerBtn() : s.adbSyncRoleBtn(),
                ui.cAccent, Color.WHITE);
        repairBtn.setOnClickListener(v -> host.onRequestAssistantRoleRepair(pkg, snap.isXiaomiDevice));
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp1.rightMargin = ui.dp(8);
        row.addView(repairBtn, lp1);

        TextView sysBtn = ui.makeActionChip(s.systemPickerBtn(), ui.cCardAlt, ui.cText);
        sysBtn.setOnClickListener(v -> openAssistantSettings(s));
        row.addView(sysBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        container.addView(row, ui.marginBottom(ui.dp(12)));
    }

    private void addRecognitionCollapsible(
            LinearLayout container,
            UiKit ui,
            Strings s,
            List<AssistantStore.AssistantItem> recs,
            AssistantStore.AssistantSnapshot snap,
            boolean detailedMode) {

        LinearLayout card = ui.makeCard(ui.cCard, ui.cBorder);

        final LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, ui.dp(6), 0, 0);
        list.setVisibility(recExpanded ? View.VISIBLE : View.GONE);

        Set<String> dupPkgs = duplicatePackages(recs);
        Set<String> dupLabels = duplicateLabels(recs);
        ui.addRadioRow(list, null, s.noneTitle(), detailedMode ? s.recognitionNoneSub() : null,
                snap.voiceRecognitionCn == null, true, v ->
                        host.onStateMutated(store.selectRecognition(null, s).message));

        for (AssistantStore.AssistantItem item : recs) {
            boolean selected = snap.voiceRecognitionCn != null && snap.voiceRecognitionCn.equals(item.component);
            String sub = resolveSubtitle(item, detailedMode, dupPkgs, dupLabels);
            ui.addRadioRow(list, item.icon, item.label, sub, selected, false, v ->
                    host.onStateMutated(store.selectRecognition(item, s).message));
        }

        final TextView header = ui.makeFoldHeader((recExpanded ? "▼ " : "▶ ") + s.recognitionFoldTitle());
        header.setOnClickListener(v -> {
            recExpanded = !recExpanded;
            header.setText((recExpanded ? "▼ " : "▶ ") + s.recognitionFoldTitle());
            ui.animateExpandCollapse(list, recExpanded);
        });
        card.addView(header);
        card.addView(list);
        container.addView(card, ui.marginBottom(ui.dp(10)));
    }

    private void addAdvancedCollapsible(
            LinearLayout container, UiKit ui, Strings s, AssistantStore.AssistantSnapshot snap) {
        LinearLayout card = ui.makeCard(ui.cCard, ui.cBorder);

        final LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setVisibility(advancedExpanded ? View.VISIBLE : View.GONE);

        StringBuilder sb = new StringBuilder();
        sb.append(AssistantStore.KEY_VOICE_INTERACTION).append(": ")
                .append(SystemSettingsHelper.valueOrNull(snap.rawVoiceInteraction)).append('\n')
                .append(AssistantStore.KEY_VOICE_RECOGNITION).append(": ")
                .append(SystemSettingsHelper.valueOrNull(snap.rawVoiceRecognition)).append('\n')
                .append(AssistantStore.KEY_ASSISTANT).append(": ")
                .append(SystemSettingsHelper.valueOrNull(snap.rawAssistant));
        if (snap.isXiaomiDevice) {
            sb.append('\n').append(AssistantStore.KEY_SYS_LONG_PRESS_POWER).append(": ")
                    .append(SystemSettingsHelper.valueOrNull(snap.rawPowerKey))
                    .append('\n').append(AssistantStore.KEY_SYS_LONG_PRESS_XIAOAI).append(": ")
                    .append(SystemSettingsHelper.valueOrNull(snap.rawPowerXiaoAi));
        }
        final String snapshot = sb.toString();

        TextView mono = new TextView(activity);
        mono.setText(snapshot);
        mono.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        mono.setTypeface(Typeface.MONOSPACE);
        mono.setTextColor(ui.cSubtext);
        mono.setTextIsSelectable(true);
        mono.setPadding(0, ui.dp(10), 0, ui.dp(8));
        body.addView(mono);

        final String pkg = snap.voiceInteractionCn != null ? snap.voiceInteractionCn.getPackageName() : null;
        final String pcCmd = "adb shell \"" + AssistantStore.buildPowerKeyRepairCommand(pkg, snap.isXiaomiDevice) + "\"";
        LinearLayout btnRow = new LinearLayout(activity);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView copyCfg = ui.makeActionChip(s.copyConfigBtn(), ui.cCardAlt, ui.cText);
        copyCfg.setOnClickListener(v -> host.onCopyText("Assistant Snapshot", snapshot, s.configCopiedToast()));
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp1.rightMargin = ui.dp(8);
        btnRow.addView(copyCfg, lp1);

        TextView copyPc = ui.makeActionChip(s.copyPcCmdBtn(), ui.cCardAlt, ui.cText);
        copyPc.setOnClickListener(v -> host.onCopyText("Assistant ADB", pcCmd, s.adbCmdCopiedToast()));
        btnRow.addView(copyPc, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        body.addView(btnRow, ui.marginBottom(0));

        final TextView header = ui.makeFoldHeader((advancedExpanded ? "▼ " : "▶ ") + s.advancedHelpTitle());
        header.setOnClickListener(v -> {
            advancedExpanded = !advancedExpanded;
            header.setText((advancedExpanded ? "▼ " : "▶ ") + s.advancedHelpTitle());
            ui.animateExpandCollapse(body, advancedExpanded);
        });
        card.addView(header);
        card.addView(body);
        container.addView(card, ui.marginBottom(ui.dp(8)));
    }

    private void addDescLine(LinearLayout container, UiKit ui, String text) {
        TextView tv = new TextView(activity);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setTextColor(ui.cSubtext);
        tv.setPadding(ui.dp(4), 0, ui.dp(4), ui.dp(6));
        container.addView(tv);
    }

    private static Set<String> duplicatePackages(List<AssistantStore.AssistantItem> items) {
        List<String> pkgs = new ArrayList<>(items.size());
        for (AssistantStore.AssistantItem it : items) pkgs.add(it.packageName);
        return UiKit.findDuplicateStrings(pkgs);
    }

    private static Set<String> duplicateLabels(List<AssistantStore.AssistantItem> items) {
        List<String> labels = new ArrayList<>(items.size());
        for (AssistantStore.AssistantItem it : items) labels.add(it.label);
        return UiKit.findDuplicateStrings(labels);
    }

    private static String resolveSubtitle(
            AssistantStore.AssistantItem item,
            boolean detailedMode,
            Set<String> dupPkgs,
            Set<String> dupLabels) {
        if (detailedMode) {
            return UiKit.formatServiceSubtitle(item.packageName, item.component, dupPkgs);
        }
        if (dupLabels.contains(item.label)) {
            return UiKit.formatServiceSubtitle(item.packageName, item.component, dupPkgs);
        }
        return null;
    }

    private LinearLayout.LayoutParams wrapRight(UiKit ui, int dpRight) {
        LinearLayout.LayoutParams lp = ui.wrapParams();
        lp.rightMargin = ui.dp(dpRight);
        return lp;
    }

    private void openAssistantSettings(Strings s) {
        try {
            UiKit.launchSettingsNewTask(activity, new Intent("android.settings.VOICE_INPUT_SETTINGS"));
        } catch (Exception e) {
            try {
                UiKit.launchSettingsNewTask(activity, new Intent("android.settings.MANAGE_DEFAULT_APPS_SETTINGS"));
            } catch (Exception e2) {
                host.onStateMutated(s.pickerFailedToast(e2.getClass().getSimpleName()));
            }
        }
    }
}

package io.github.toruolenyeva.sysswitcher.modules.passkey;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import io.github.toruolenyeva.sysswitcher.Strings;
import io.github.toruolenyeva.sysswitcher.UiKit;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Passkey & Autofill panel supporting Compact/Detailed mode, unified package-name subtitles,
 * smooth in-place collapsible cards, and direct Help & FAQ access.
 */
public final class PasskeyPanel {

    public interface Host {
        void onStateMutated(String toastMsg);
        void onCopyText(String label, String text, String toastMsg);
    }

    private final Activity activity;
    private final CredentialStore store;
    private final Host host;
    private boolean autofillExpanded;
    private boolean advancedExpanded;

    public PasskeyPanel(Activity activity, CredentialStore store, Host host) {
        this.activity = activity;
        this.store = store;
        this.host = host;
    }

    public void render(LinearLayout container, UiKit ui, Strings s, boolean detailedMode) {
        final List<CredentialStore.ServiceItem> credProviders =
                store.queryServices(CredentialStore.ACTION_CREDENTIAL_PROVIDER);
        final List<CredentialStore.ServiceItem> autofillProviders =
                store.queryServices(CredentialStore.ACTION_AUTOFILL_SERVICE);
        final CredentialStore.StateSnapshot state = store.loadSnapshot(credProviders);

        if (!state.ghostPointers.isEmpty()) {
            addGhostPointerCard(container, ui, s, state.ghostPointers);
        }

        addPrimarySection(container, ui, s, credProviders, autofillProviders, state, detailedMode);
        addAdditionalSection(container, ui, s, credProviders, state, detailedMode);
        addQuickActionsRow(container, ui, s, state);
        addAutofillCollapsible(container, ui, s, autofillProviders, state, detailedMode);
        addAdvancedCollapsible(container, ui, s, state);
    }

    private void addGhostPointerCard(LinearLayout container, UiKit ui, Strings s, List<String> ghosts) {
        LinearLayout card = ui.makeCard(ui.cWarnBg, ui.cWarnText);
        TextView title = new TextView(activity);
        title.setText(s.ghostTitle());
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(ui.cWarnText);
        card.addView(title);

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ghosts.size(); i++) {
            if (i > 0) sb.append('\n');
            sb.append("• ").append(ghosts.get(i));
        }
        TextView body = new TextView(activity);
        body.setText(sb.toString());
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        body.setTypeface(Typeface.MONOSPACE);
        body.setTextColor(ui.cText);
        body.setPadding(0, ui.dp(6), 0, ui.dp(10));
        card.addView(body);

        TextView fixBtn = ui.makeActionChip(s.cleanGhostBtn(), ui.cWarnText, Color.WHITE);
        fixBtn.setOnClickListener(v -> host.onStateMutated(store.cleanGhostPointers(s).message));
        card.addView(fixBtn, ui.wrapParams());
        container.addView(card, ui.marginBottom(ui.dp(14)));
    }

    private void addPrimarySection(
            LinearLayout container,
            UiKit ui,
            Strings s,
            List<CredentialStore.ServiceItem> credProviders,
            List<CredentialStore.ServiceItem> autofillProviders,
            CredentialStore.StateSnapshot state,
            boolean detailedMode) {

        ui.addSectionHeader(container, s.primarySectionTitle(), null);
        if (detailedMode) {
            addDescLine(container, ui, s.primaryDetailedDesc());
        }
        LinearLayout card = ui.makeCard(ui.cCard, ui.cBorder);
        card.setPadding(0, ui.dp(4), 0, ui.dp(4));

        Set<String> dupPkgs = duplicatePackages(credProviders);
        Set<String> dupLabels = duplicateLabels(credProviders);
        ui.addRadioRow(card, null, s.noneTitle(), detailedMode ? s.primaryNoneSub() : null,
                state.primaryCn == null, true, v ->
                        host.onStateMutated(store.selectPrimary(null, autofillProviders, state.enabledCreds, s).message));

        for (CredentialStore.ServiceItem item : credProviders) {
            boolean selected = state.primaryCn != null && state.primaryCn.equals(item.component);
            String sub = resolveSubtitle(item, detailedMode, dupPkgs, dupLabels);
            ui.addRadioRow(card, item.icon, item.label, sub, selected, false, v ->
                    host.onStateMutated(store.selectPrimary(item, autofillProviders, state.enabledCreds, s).message));
        }
        container.addView(card, ui.marginBottom(ui.dp(14)));
    }

    private void addAdditionalSection(
            LinearLayout container,
            UiKit ui,
            Strings s,
            List<CredentialStore.ServiceItem> credProviders,
            CredentialStore.StateSnapshot state,
            boolean detailedMode) {

        int enabledCount = 0;
        for (CredentialStore.ServiceItem item : credProviders) {
            if (state.enabledCreds.contains(item.component)) enabledCount++;
        }
        ui.addSectionHeader(container, s.additionalSectionTitle(), enabledCount + " / " + credProviders.size());
        if (detailedMode) {
            addDescLine(container, ui, s.additionalDetailedDesc());
        }

        LinearLayout card = ui.makeCard(ui.cCard, ui.cBorder);
        card.setPadding(0, ui.dp(4), 0, ui.dp(4));

        if (credProviders.isEmpty()) {
            TextView empty = new TextView(activity);
            empty.setText(s.noCredServices());
            empty.setTextColor(ui.cSubtext);
            empty.setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14));
            card.addView(empty);
        } else {
            Set<String> dupPkgs = duplicatePackages(credProviders);
            Set<String> dupLabels = duplicateLabels(credProviders);
            for (int i = 0; i < credProviders.size(); i++) {
                CredentialStore.ServiceItem item = credProviders.get(i);
                boolean isPrimary = state.primaryCn != null && state.primaryCn.equals(item.component);
                boolean isChecked = state.enabledCreds.contains(item.component);
                String sub = resolveSubtitle(item, detailedMode, dupPkgs, dupLabels);
                addSwitchRow(card, ui, s, item, sub, isPrimary, isChecked, i == 0, credProviders, state.autofillCn);
            }
        }
        container.addView(card, ui.marginBottom(ui.dp(12)));
    }

    private void addQuickActionsRow(
            LinearLayout container, UiKit ui, Strings s, CredentialStore.StateSnapshot state) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);

        TextView reapplyBtn = ui.makeActionChip(s.reapplyBtn(), ui.cAccent, Color.WHITE);
        reapplyBtn.setOnClickListener(v ->
                host.onStateMutated(store.reapplyAll(state.primaryCn, state.enabledCreds, state.autofillCn, s).message));
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp1.rightMargin = ui.dp(8);
        row.addView(reapplyBtn, lp1);

        TextView sysBtn = ui.makeActionChip(s.systemPickerBtn(), ui.cCardAlt, ui.cText);
        sysBtn.setOnClickListener(v -> openNativePicker(s));
        row.addView(sysBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        container.addView(row, ui.marginBottom(ui.dp(12)));
    }

    private void addAutofillCollapsible(
            LinearLayout container,
            UiKit ui,
            Strings s,
            List<CredentialStore.ServiceItem> autofillProviders,
            CredentialStore.StateSnapshot state,
            boolean detailedMode) {

        LinearLayout card = ui.makeCard(ui.cCard, ui.cBorder);

        final LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, ui.dp(6), 0, 0);
        list.setVisibility(autofillExpanded ? View.VISIBLE : View.GONE);

        Set<String> dupPkgs = duplicatePackages(autofillProviders);
        Set<String> dupLabels = duplicateLabels(autofillProviders);
        ui.addRadioRow(list, null, s.noneTitle(), detailedMode ? s.autofillNoneSub() : null,
                state.autofillCn == null, true, v ->
                        host.onStateMutated(store.setAutofill(null, s).message));

        for (CredentialStore.ServiceItem item : autofillProviders) {
            boolean selected = state.autofillCn != null && state.autofillCn.equals(item.component);
            String sub = resolveSubtitle(item, detailedMode, dupPkgs, dupLabels);
            ui.addRadioRow(list, item.icon, item.label, sub, selected, false, v ->
                    host.onStateMutated(store.setAutofill(item, s).message));
        }

        final TextView header = ui.makeFoldHeader((autofillExpanded ? "▼ " : "▶ ") + s.autofillFoldTitle());
        header.setOnClickListener(v -> {
            autofillExpanded = !autofillExpanded;
            header.setText((autofillExpanded ? "▼ " : "▶ ") + s.autofillFoldTitle());
            ui.animateExpandCollapse(list, autofillExpanded);
        });
        card.addView(header);
        card.addView(list);
        container.addView(card, ui.marginBottom(ui.dp(10)));
    }

    private void addAdvancedCollapsible(
            LinearLayout container, UiKit ui, Strings s, CredentialStore.StateSnapshot state) {
        LinearLayout card = ui.makeCard(ui.cCard, ui.cBorder);

        final LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setVisibility(advancedExpanded ? View.VISIBLE : View.GONE);

        final String pTag = state.rawPrimary != null ? s.labelLiveRead() : s.labelMirrored();
        final String lTag = state.rawCredList != null ? s.labelLiveRead() : s.labelMirrored();
        final String pShow = state.primaryCn != null ? state.primaryCn.flattenToString() : null;
        final String lShow = CredentialStore.joinComponents(state.enabledCreds);
        final String snapshot = CredentialStore.KEY_CRED_PRIMARY + " (" + pTag + "): "
                + CredentialStore.valueOrNull(pShow)
                + "\n" + CredentialStore.KEY_CRED_LIST + " (" + lTag + "): "
                + CredentialStore.valueOrNull(lShow)
                + "\n" + CredentialStore.KEY_AUTOFILL + " (" + s.labelLiveRead() + "): "
                + CredentialStore.valueOrNull(state.rawAutofill);

        TextView mono = new TextView(activity);
        mono.setText(snapshot);
        mono.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        mono.setTypeface(Typeface.MONOSPACE);
        mono.setTextColor(ui.cSubtext);
        mono.setTextIsSelectable(true);
        mono.setPadding(0, ui.dp(10), 0, ui.dp(8));
        body.addView(mono);

        TextView copyCfg = ui.makeActionChip(s.copyConfigBtn(), ui.cCardAlt, ui.cText);
        copyCfg.setOnClickListener(v -> host.onCopyText("Passkey Snapshot", snapshot, s.configCopiedToast()));
        body.addView(copyCfg, ui.wrapParams());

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

    private static Set<String> duplicatePackages(List<CredentialStore.ServiceItem> items) {
        List<String> pkgs = new ArrayList<>(items.size());
        for (CredentialStore.ServiceItem it : items) pkgs.add(it.packageName);
        return UiKit.findDuplicateStrings(pkgs);
    }

    private static Set<String> duplicateLabels(List<CredentialStore.ServiceItem> items) {
        List<String> labels = new ArrayList<>(items.size());
        for (CredentialStore.ServiceItem it : items) labels.add(it.label);
        return UiKit.findDuplicateStrings(labels);
    }

    private static String resolveSubtitle(
            CredentialStore.ServiceItem item,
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

    private void addSwitchRow(
            LinearLayout parent,
            UiKit ui,
            Strings s,
            CredentialStore.ServiceItem item,
            String subtitle,
            boolean isPrimary,
            boolean isChecked,
            boolean isFirst,
            List<CredentialStore.ServiceItem> credProviders,
            ComponentName autofillCn) {

        if (!isFirst) parent.addView(ui.makeDivider());

        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12));
        row.setBackground(ui.rowRipple());
        row.setClickable(true);
        row.setFocusable(true);

        if (item.icon != null) {
            ImageView iv = new ImageView(activity);
            iv.setImageDrawable(item.icon);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(ui.dp(34), ui.dp(34));
            ilp.rightMargin = ui.dp(12);
            row.addView(iv, ilp);
        }

        LinearLayout textCol = new LinearLayout(activity);
        textCol.setOrientation(LinearLayout.VERTICAL);

        LinearLayout titleRow = new LinearLayout(activity);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvTitle = new TextView(activity);
        tvTitle.setText(item.label);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvTitle.setTextColor(ui.cText);
        tvTitle.setTypeface(isChecked ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        titleRow.addView(tvTitle);

        if (isPrimary) {
            TextView badge = new TextView(activity);
            badge.setText(s.primaryBadge());
            badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
            badge.setTypeface(Typeface.DEFAULT_BOLD);
            badge.setTextColor(ui.cAccent);
            badge.setPadding(ui.dp(6), ui.dp(1), ui.dp(6), ui.dp(1));
            badge.setBackground(ui.roundRect(ui.cPrimaryBadgeBg, 0, ui.dp(6)));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.leftMargin = ui.dp(8);
            titleRow.addView(badge, blp);
        }
        textCol.addView(titleRow);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView tvSub = new TextView(activity);
            tvSub.setText(subtitle);
            tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            tvSub.setTextColor(ui.cSubtext);
            tvSub.setSingleLine(true);
            tvSub.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            textCol.addView(tvSub);
        }

        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.rightMargin = ui.dp(10);
        row.addView(textCol, tlp);

        final Switch sw = new Switch(activity);
        sw.setContentDescription(s.switchContentDesc(item.label));
        sw.setChecked(isChecked);
        if (Build.VERSION.SDK_INT >= 24) {
            sw.setThumbTintList(ColorStateList.valueOf(Color.WHITE));
            sw.setTrackTintList(new ColorStateList(
                    new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                    new int[]{ui.cAccent, ui.cSwitchTrackOff}
            ));
        }
        sw.setOnCheckedChangeListener((buttonView, checked) ->
                host.onStateMutated(store.toggleAdditional(item, checked, credProviders, autofillCn, s).message));
        row.setOnClickListener(v -> sw.toggle());
        row.addView(sw);
        parent.addView(row);
    }

    private void openNativePicker(Strings s) {
        try {
            Intent intent = new Intent("android.settings.REQUEST_SET_AUTOFILL_SERVICE");
            intent.setData(Uri.parse("package:" + activity.getPackageName()));
            UiKit.launchSettingsNewTask(activity, intent);
        } catch (Exception e) {
            try {
                Intent fallback = new Intent("android.settings.CREDENTIAL_PROVIDER");
                fallback.setData(Uri.parse("package:" + activity.getPackageName()));
                UiKit.launchSettingsNewTask(activity, fallback);
            } catch (Exception e2) {
                host.onStateMutated(s.pickerFailedToast(e2.getClass().getSimpleName()));
            }
        }
    }
}

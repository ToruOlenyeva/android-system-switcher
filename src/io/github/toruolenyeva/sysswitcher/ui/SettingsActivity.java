package io.github.toruolenyeva.sysswitcher.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import io.github.toruolenyeva.sysswitcher.R;
import io.github.toruolenyeva.sysswitcher.Strings;
import io.github.toruolenyeva.sysswitcher.UiKit;
import io.github.toruolenyeva.sysswitcher.core.module.ModuleRegistry;
import io.github.toruolenyeva.sysswitcher.core.settings.AppPrefs;
import io.github.toruolenyeva.sysswitcher.core.update.AppUpdater;

import java.util.List;

/**
 * Streamlined 2-card Settings screen with zero-flicker in-place update status and animation toggle,
 * hosting Layout Mode, Animations, Language, Modules, Help & FAQ, Updates, and custom About dialog.
 */
public final class SettingsActivity extends Activity {

    private ScrollView scrollView;
    private LinearLayout contentColumn;
    private TextView updateSubView;
    private AppPrefs prefs;
    private ModuleRegistry registry;
    private UiKit ui;
    private Strings s;
    private boolean checkingUpdate;
    private String updateSubStatus = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        super.onCreate(savedInstanceState);

        prefs = new AppPrefs(this);
        registry = new ModuleRegistry(this);
        ui = new UiKit(this);
        s = Strings.load(this);

        scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(ui.cBg);
        scrollView.setClipToPadding(false);
        scrollView.setFillViewport(true);
        scrollView.setVerticalScrollBarEnabled(false);

        contentColumn = new LinearLayout(this);
        contentColumn.setOrientation(LinearLayout.VERTICAL);
        scrollView.addView(contentColumn, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final int baseH = ui.dp(16);
        final int baseTop = ui.dp(12);
        final int baseBottom = ui.dp(28);
        contentColumn.setPadding(baseH, baseTop, baseH, baseBottom);

        scrollView.setOnApplyWindowInsetsListener((v, insets) -> {
            int left, top, right, bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets sysBars = insets.getInsets(WindowInsets.Type.systemBars());
                left = sysBars.left;
                top = sysBars.top;
                right = sysBars.right;
                bottom = sysBars.bottom;
            } else {
                left = insets.getSystemWindowInsetLeft();
                top = insets.getSystemWindowInsetTop();
                right = insets.getSystemWindowInsetRight();
                bottom = insets.getSystemWindowInsetBottom();
            }
            contentColumn.setPadding(baseH + left, baseTop + top, baseH + right, baseBottom + bottom);
            return insets;
        });

        setContentView(scrollView);
        ui.applySystemBarColors(this);
        render();
    }

    @Override
    public void finish() {
        super.finish();
        if (prefs != null && !prefs.isAnimationsEnabled()) {
            overridePendingTransition(0, 0);
        }
    }

    private void render() {
        ui = new UiKit(this);
        s = Strings.load(this);
        ui.applySystemBarColors(this);
        scrollView.setBackgroundColor(ui.cBg);
        contentColumn.removeAllViews();

        addHeader();
        addDisplaySection();
        addAppAndSupportSection();
    }

    private void addHeader() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, 0, 0, ui.dp(16));

        TextView back = new TextView(this);
        back.setText("←");
        back.setGravity(Gravity.CENTER);
        back.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        back.setTextColor(ui.cText);
        back.setBackground(ui.rippleRect(ui.cCard, ui.cBorder, ui.dp(12)));
        back.setClickable(true);
        back.setFocusable(true);
        ui.attachPressScale(back);
        back.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ui.dp(40), ui.dp(40));
        blp.rightMargin = ui.dp(12);
        row.addView(back, blp);

        TextView title = new TextView(this);
        title.setText(s.settingsTitle());
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(ui.cText);
        row.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        contentColumn.addView(row);
    }

    private void addDisplaySection() {
        ui.addSectionHeader(contentColumn, s.settingsSectionDisplay(), null);
        LinearLayout card = ui.makeCard(ui.cCard, ui.cBorder);
        card.setPadding(0, ui.dp(4), 0, ui.dp(4));

        // 1. Compact / Detailed mode
        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setOrientation(LinearLayout.VERTICAL);
        modeRow.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12));
        TextView modeTitle = new TextView(this);
        modeTitle.setText(s.settingsUiModeTitle());
        modeTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        modeTitle.setTextColor(ui.cText);
        modeRow.addView(modeTitle);
        TextView modeSub = new TextView(this);
        modeSub.setText(s.settingsUiModeSub());
        modeSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        modeSub.setTextColor(ui.cSubtext);
        modeRow.addView(modeSub, ui.marginBottom(ui.dp(10)));

        boolean detailed = prefs.isDetailedMode();
        modeRow.addView(makeSegmented(
                new String[]{s.modeCompactLabel(), s.modeDetailedLabel()},
                detailed ? 1 : 0,
                idx -> {
                    prefs.setDetailedMode(idx == 1);
                    render();
                }));
        card.addView(modeRow);
        card.addView(makeFullDivider());

        // 2. Animations toggle (in-place update, zero screen flicker)
        LinearLayout animRow = new LinearLayout(this);
        animRow.setOrientation(LinearLayout.HORIZONTAL);
        animRow.setGravity(Gravity.CENTER_VERTICAL);
        animRow.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12));
        animRow.setBackground(ui.rowRipple());
        animRow.setClickable(true);
        animRow.setFocusable(true);

        LinearLayout animText = new LinearLayout(this);
        animText.setOrientation(LinearLayout.VERTICAL);
        TextView animTitle = new TextView(this);
        animTitle.setText(s.settingsAnimTitle());
        animTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        animTitle.setTextColor(ui.cText);
        animText.addView(animTitle);
        TextView animSub = new TextView(this);
        animSub.setText(s.settingsAnimSub());
        animSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        animSub.setTextColor(ui.cSubtext);
        animText.addView(animSub);
        LinearLayout.LayoutParams atlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        atlp.rightMargin = ui.dp(10);
        animRow.addView(animText, atlp);

        final Switch sw = new Switch(this);
        sw.setChecked(prefs.isAnimationsEnabled());
        if (Build.VERSION.SDK_INT >= 24) {
            sw.setThumbTintList(ColorStateList.valueOf(Color.WHITE));
            sw.setTrackTintList(new ColorStateList(
                    new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                    new int[]{ui.cAccent, ui.cSwitchTrackOff}));
        }
        sw.setOnCheckedChangeListener((btn, checked) -> {
            prefs.setAnimationsEnabled(checked);
            ui = new UiKit(this);
        });
        animRow.setOnClickListener(v -> sw.toggle());
        animRow.addView(sw);
        card.addView(animRow);
        card.addView(makeFullDivider());

        // 3. Language selector
        LinearLayout langRow = new LinearLayout(this);
        langRow.setOrientation(LinearLayout.VERTICAL);
        langRow.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12));
        TextView langTitle = new TextView(this);
        langTitle.setText(s.settingsLangTitle());
        langTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        langTitle.setTextColor(ui.cText);
        langRow.addView(langTitle, ui.marginBottom(ui.dp(10)));

        String curLang = prefs.getLangMode();
        int langIdx = AppPrefs.LANG_ZH.equals(curLang) ? 1 : (AppPrefs.LANG_EN.equals(curLang) ? 2 : 0);
        langRow.addView(makeSegmented(
                new String[]{s.langAutoLabel(), "中文", "EN"},
                langIdx,
                idx -> {
                    String next = idx == 1 ? AppPrefs.LANG_ZH : (idx == 2 ? AppPrefs.LANG_EN : AppPrefs.LANG_AUTO);
                    Strings.setLangMode(this, next);
                    render();
                }));
        card.addView(langRow);
        card.addView(makeFullDivider());

        // 4. Built-in Modules row (exclusive home for module toggles)
        List<String> enabled = registry.getEnabledModules();
        StringBuilder summary = new StringBuilder();
        for (int i = 0; i < enabled.size(); i++) {
            if (i > 0) summary.append(" · ");
            summary.append(s.moduleLabel(enabled.get(i)));
        }
        card.addView(makeNavRow(s.modulesDialogTitle(), summary.toString(), this::showModulesDialog, false));

        contentColumn.addView(card, ui.marginBottom(ui.dp(16)));
    }

    private void addAppAndSupportSection() {
        final String curVer = AppUpdater.getCurrentVersion(this);
        ui.addSectionHeader(contentColumn, s.settingsSectionApp(), null);
        LinearLayout card = ui.makeCard(ui.cCard, ui.cBorder);
        card.setPadding(0, ui.dp(4), 0, ui.dp(4));

        card.addView(makeNavRow(s.helpFaqTitle(), s.settingsHelpSub(),
                () -> HelpActivity.launch(this, registry.getActiveTab(), prefs.isAnimationsEnabled()), false));
        card.addView(makeFullDivider());

        String updateSub = checkingUpdate
                ? s.updateCheckingText()
                : (updateSubStatus.isEmpty() ? s.updateCurrentVerSub(curVer) : updateSubStatus);
        card.addView(makeNavRow(s.updateCheckTitle(), updateSub, this::runUpdateCheck, true));
        card.addView(makeFullDivider());

        card.addView(makeNavRow(s.aboutTitle(), "v" + curVer + " · MIT", this::showAboutDialog, false));

        contentColumn.addView(card, ui.marginBottom(ui.dp(8)));
    }

    private LinearLayout makeSegmented(String[] labels, int selectedIndex, SegmentListener listener) {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(ui.dp(3), ui.dp(3), ui.dp(3), ui.dp(3));
        bar.setBackground(ui.roundRect(ui.cCardAlt, ui.cBorder, ui.dp(12)));

        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            boolean sel = i == selectedIndex;
            TextView tv = new TextView(this);
            tv.setText(labels[i]);
            tv.setGravity(Gravity.CENTER);
            tv.setSingleLine(true);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            tv.setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            tv.setTextColor(sel ? Color.WHITE : ui.cSubtext);
            tv.setPadding(ui.dp(8), ui.dp(8), ui.dp(8), ui.dp(8));
            tv.setBackground(sel ? ui.roundRect(ui.cAccent, 0, ui.dp(9)) : ui.rowRipple());
            tv.setClickable(true);
            tv.setFocusable(true);
            ui.attachPressScale(tv);
            tv.setOnClickListener(v -> {
                if (idx != selectedIndex) listener.onSelected(idx);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i < labels.length - 1) lp.rightMargin = ui.dp(3);
            bar.addView(tv, lp);
        }
        return bar;
    }

    private interface SegmentListener {
        void onSelected(int index);
    }

    private LinearLayout makeNavRow(String titleText, String subtitleText, Runnable onClick, boolean isUpdateRow) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(ui.dp(14), ui.dp(13), ui.dp(14), ui.dp(13));
        row.setBackground(ui.rowRipple());
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> onClick.run());

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText(titleText);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        title.setTextColor(ui.cText);
        col.addView(title);

        if (subtitleText != null && !subtitleText.isEmpty()) {
            TextView sub = new TextView(this);
            sub.setText(subtitleText);
            sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            sub.setTextColor(ui.cSubtext);
            sub.setSingleLine(true);
            col.addView(sub);
            if (isUpdateRow) {
                updateSubView = sub;
            }
        }
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView chevron = new TextView(this);
        chevron.setText("›");
        chevron.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        chevron.setTextColor(ui.cSubtext);
        chevron.setPadding(ui.dp(8), 0, 0, 0);
        row.addView(chevron, ui.wrapParams());
        return row;
    }

    private View makeFullDivider() {
        View d = new View(this);
        d.setBackgroundColor(ui.cBorder);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1);
        lp.leftMargin = ui.dp(14);
        lp.rightMargin = ui.dp(14);
        d.setLayoutParams(lp);
        return d;
    }

    private void showModulesDialog() {
        final List<String> all = ModuleRegistry.ALL_MODULES;
        final String[] labels = new String[all.size()];
        final boolean[] checked = new boolean[all.size()];
        for (int i = 0; i < all.size(); i++) {
            labels[i] = s.moduleLabel(all.get(i));
            checked[i] = registry.isEnabled(all.get(i));
        }
        new AlertDialog.Builder(this)
                .setTitle(s.modulesDialogTitle())
                .setMultiChoiceItems(labels, checked, (dialog, which, isChecked) -> {
                    boolean ok = registry.setEnabled(all.get(which), isChecked);
                    if (!ok) {
                        checked[which] = true;
                        ((AlertDialog) dialog).getListView().setItemChecked(which, true);
                        toast(s.modulesKeepOneToast());
                    }
                    render();
                })
                .setPositiveButton(s.modulesDialogDone(), (dialog, which) -> render())
                .show();
    }

    private void runUpdateCheck() {
        if (checkingUpdate) return;
        checkingUpdate = true;
        updateSubStatus = s.updateCheckingText();
        if (updateSubView != null) updateSubView.setText(updateSubStatus);
        AppUpdater.checkForUpdate(this, result -> {
            checkingUpdate = false;
            if (result.status == AppUpdater.Status.UPDATE_AVAILABLE) {
                updateSubStatus = s.updateAvailableBadge(result.latestTag);
                if (updateSubView != null) updateSubView.setText(updateSubStatus);
                showUpdateDialog(result);
            } else if (result.status == AppUpdater.Status.UP_TO_DATE) {
                updateSubStatus = s.updateUpToDateText(result.currentVersion);
                if (updateSubView != null) updateSubView.setText(updateSubStatus);
                toast(updateSubStatus);
            } else if (result.status == AppUpdater.Status.NO_RELEASE) {
                updateSubStatus = s.updateNoReleaseText();
                if (updateSubView != null) updateSubView.setText(updateSubStatus);
                new AlertDialog.Builder(this)
                        .setTitle(s.updateCheckTitle())
                        .setMessage(s.updateNoReleaseDialogBody())
                        .setNegativeButton(s.modulesDialogDone(), null)
                        .setPositiveButton(s.openBrowserBtn(),
                                (d, w) -> AppUpdater.openBrowser(this, AppUpdater.RELEASES_URL, s))
                        .show();
            } else {
                updateSubStatus = s.updateCheckFailedText(result.errorMsg);
                if (updateSubView != null) updateSubView.setText(updateSubStatus);
                toast(updateSubStatus);
            }
        });
    }

    private void showUpdateDialog(AppUpdater.CheckResult res) {
        String notes = res.releaseNotes.isEmpty() ? s.updateNoNotesText() : res.releaseNotes;
        if (notes.length() > 800) {
            notes = notes.substring(0, 800) + "...";
        }
        String msg = res.currentVersion + "  →  " + res.latestTag + "\n\n" + notes;
        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(s.updateAvailableTitle(res.latestTag))
                .setMessage(msg)
                .setNegativeButton(s.cancelBtn(), null)
                .setNeutralButton(s.openBrowserBtn(),
                        (d, w) -> AppUpdater.openBrowser(this, res.htmlUrl, s));
        if (!res.apkUrl.isEmpty()) {
            b.setPositiveButton(s.updateDownloadBtn(),
                    (d, w) -> AppUpdater.downloadAndInstallApk(this, res.apkUrl, res.apkName, s));
        }
        b.show();
    }

    private void showAboutDialog() {
        final String curVer = AppUpdater.getCurrentVersion(this);
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout card = ui.makeCard(ui.cCard, ui.cBorder);
        card.setPadding(ui.dp(20), ui.dp(20), ui.dp(20), ui.dp(18));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_launcher);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(ui.dp(48), ui.dp(48));
        ilp.rightMargin = ui.dp(12);
        top.addView(icon, ilp);

        LinearLayout headText = new LinearLayout(this);
        headText.setOrientation(LinearLayout.VERTICAL);
        TextView name = new TextView(this);
        name.setText(s.appTitle() + "  v" + curVer);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(ui.cText);
        headText.addView(name);

        TextView pkg = new TextView(this);
        pkg.setText(getPackageName());
        pkg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        pkg.setTypeface(Typeface.MONOSPACE);
        pkg.setTextColor(ui.cSubtext);
        headText.addView(pkg);
        top.addView(headText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(top, ui.marginBottom(ui.dp(14)));

        TextView body = new TextView(this);
        body.setText(s.aboutDialogBody(curVer, getPackageName()));
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        body.setTextColor(ui.cSubtext);
        body.setLineSpacing(ui.dp(3), 1f);
        card.addView(body, ui.marginBottom(ui.dp(16)));

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        TextView homeBtn = ui.makeActionChip(s.settingsHomepageTitle(), ui.cAccent, Color.WHITE);
        homeBtn.setOnClickListener(v -> {
            dialog.dismiss();
            AppUpdater.openBrowser(this, AppUpdater.REPO_URL, s);
        });
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp1.rightMargin = ui.dp(8);
        btnRow.addView(homeBtn, lp1);

        TextView doneBtn = ui.makeActionChip(s.modulesDialogDone(), ui.cCardAlt, ui.cText);
        doneBtn.setOnClickListener(v -> dialog.dismiss());
        btnRow.addView(doneBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.7f));
        card.addView(btnRow);

        dialog.setContentView(card);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            int w = Math.round(getResources().getDisplayMetrics().widthPixels * 0.88f);
            dialog.getWindow().setLayout(w, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}

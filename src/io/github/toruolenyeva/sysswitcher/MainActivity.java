package io.github.toruolenyeva.sysswitcher;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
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
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import io.github.toruolenyeva.sysswitcher.core.adb.AdbMdnsDiscovery;
import io.github.toruolenyeva.sysswitcher.core.adb.AdbPairingReceiver;
import io.github.toruolenyeva.sysswitcher.core.module.ModuleRegistry;
import io.github.toruolenyeva.sysswitcher.core.settings.AppPrefs;
import io.github.toruolenyeva.sysswitcher.core.settings.SystemSettingsHelper;
import io.github.toruolenyeva.sysswitcher.modules.assistant.AssistantPanel;
import io.github.toruolenyeva.sysswitcher.modules.assistant.AssistantStore;
import io.github.toruolenyeva.sysswitcher.modules.passkey.CredentialStore;
import io.github.toruolenyeva.sysswitcher.modules.passkey.PasskeyPanel;
import io.github.toruolenyeva.sysswitcher.ui.AdbPanel;
import io.github.toruolenyeva.sysswitcher.ui.HelpActivity;
import io.github.toruolenyeva.sysswitcher.ui.ModulePagerView;
import io.github.toruolenyeva.sysswitcher.ui.SettingsActivity;

import java.util.ArrayList;
import java.util.List;

/**
 * Modular shell featuring horizontal swipe switching, real-time tab slider indicator,
 * Compact/Detailed layout mode, toggleable animations, and a dedicated Settings screen.
 */
public class MainActivity extends Activity {

    private static final int REQ_NOTIF_PERM = 1001;

    private LinearLayout rootColumn;
    private LinearLayout topChrome;
    private LinearLayout permRow;
    private TextView permPill;
    private FrameLayout tabBarFrame;
    private View tabIndicator;
    private List<TextView> tabLabels = new ArrayList<>();
    private ModulePagerView pager;
    private List<String> pageModuleIds = new ArrayList<>();
    private List<ScrollView> pageScrolls = new ArrayList<>();
    private List<LinearLayout> pageColumns = new ArrayList<>();

    private AppPrefs appPrefs;
    private UiKit ui;
    private Strings s;
    private SystemSettingsHelper sys;
    private ModuleRegistry registry;
    private CredentialStore credStore;
    private AssistantStore assistantStore;
    private PasskeyPanel passkeyPanel;
    private AssistantPanel assistantPanel;
    private AdbPanel adbPanel;
    private AdbMdnsDiscovery mdns;

    private boolean lastDetailed;
    private boolean lastAnim;
    private String lastLang;
    private boolean lastDark;

    private int baseH;
    private int baseTop;
    private int baseBottom;
    private int insetLeft;
    private int insetTop;
    private int insetRight;
    private int insetBottom;

    private final BroadcastReceiver adbResultReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || !AdbPairingReceiver.ACTION_ADB_UPDATED.equals(intent.getAction())) return;
            String msg = intent.getStringExtra(AdbPairingReceiver.EXTRA_LAST_RESULT);
            if (msg != null) {
                adbPanel.appendLog(msg);
                toast(msg);
            }
            refreshAllPages();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        super.onCreate(savedInstanceState);

        appPrefs = new AppPrefs(this);
        sys = new SystemSettingsHelper(this);
        registry = new ModuleRegistry(this);
        credStore = new CredentialStore(this);
        assistantStore = new AssistantStore(this);
        ui = new UiKit(this);
        s = Strings.load(this);

        baseH = ui.dp(16);
        baseTop = ui.dp(12);
        baseBottom = ui.dp(28);

        passkeyPanel = new PasskeyPanel(this, credStore, new PasskeyPanel.Host() {
            @Override
            public void onStateMutated(String toastMsg) {
                if (toastMsg != null && !toastMsg.isEmpty()) toast(toastMsg);
                refreshModulePage(ModuleRegistry.MOD_PASSKEY);
            }

            @Override
            public void onCopyText(String label, String text, String toastMsg) {
                copyText(label, text, toastMsg);
            }
        });

        assistantPanel = new AssistantPanel(this, assistantStore, new AssistantPanel.Host() {
            @Override
            public void onStateMutated(String toastMsg) {
                if (toastMsg != null && !toastMsg.isEmpty()) toast(toastMsg);
                refreshModulePage(ModuleRegistry.MOD_ASSISTANT);
            }

            @Override
            public void onCopyText(String label, String text, String toastMsg) {
                copyText(label, text, toastMsg);
            }

            @Override
            public void onRequestAssistantRoleRepair(String assistantPkg, boolean isXiaomi) {
                if (!registry.isEnabled(ModuleRegistry.MOD_ADB)) {
                    registry.setEnabled(ModuleRegistry.MOD_ADB, true);
                    rebuildShell();
                }
                switchToModule(ModuleRegistry.MOD_ADB, true);
                adbPanel.runAssistantRoleRepairAsync(s, assistantPkg, isXiaomi);
                refreshModulePage(ModuleRegistry.MOD_ADB);
            }
        });

        adbPanel = new AdbPanel(this, new AdbPanel.Host() {
            @Override
            public void onStateMutated(String toastMsg) {
                if (toastMsg != null && !toastMsg.isEmpty()) toast(toastMsg);
                updatePermissionPill();
                refreshModulePage(ModuleRegistry.MOD_ADB);
            }

            @Override
            public void onCopyText(String label, String text, String toastMsg) {
                copyText(label, text, toastMsg);
            }

            @Override
            public void onLogUpdated() {
                refreshModulePage(ModuleRegistry.MOD_ADB);
            }

            @Override
            public void onRequestNotifPermission() {
                if (Build.VERSION.SDK_INT >= 33) {
                    requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF_PERM);
                }
            }
        });

        mdns = new AdbMdnsDiscovery(this, (pairing, connect) -> {
            adbPanel.updateEndpoints(pairing, connect);
            refreshModulePage(ModuleRegistry.MOD_ADB);
        });

        rootColumn = new LinearLayout(this);
        rootColumn.setOrientation(LinearLayout.VERTICAL);
        rootColumn.setBackgroundColor(ui.cBg);

        topChrome = new LinearLayout(this);
        topChrome.setOrientation(LinearLayout.VERTICAL);
        rootColumn.addView(topChrome, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        pager = new ModulePagerView(this);
        pager.setOnPageChangeListener(new ModulePagerView.OnPageChangeListener() {
            @Override
            public void onPageScrolled(int position, float offset) {
                updateTabIndicator(position, offset);
            }

            @Override
            public void onPageSelected(int position) {
                if (position >= 0 && position < pageModuleIds.size()) {
                    String modId = pageModuleIds.get(position);
                    registry.setActiveTab(modId);
                    updateTabTextStyles(position);
                }
            }
        });
        rootColumn.addView(pager, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        rootColumn.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets sysBars = insets.getInsets(WindowInsets.Type.systemBars());
                insetLeft = sysBars.left;
                insetTop = sysBars.top;
                insetRight = sysBars.right;
                insetBottom = sysBars.bottom;
            } else {
                insetLeft = insets.getSystemWindowInsetLeft();
                insetTop = insets.getSystemWindowInsetTop();
                insetRight = insets.getSystemWindowInsetRight();
                insetBottom = insets.getSystemWindowInsetBottom();
            }
            applyInsets();
            return insets;
        });

        setContentView(rootColumn);
        ui.applySystemBarColors(this);
        rebuildShell();
    }

    @Override
    protected void onResume() {
        super.onResume();
        UiKit freshUi = new UiKit(this);
        boolean curDetailed = appPrefs.isDetailedMode();
        boolean curAnim = appPrefs.isAnimationsEnabled();
        String curLang = appPrefs.getLangMode();
        List<String> curEnabled = registry.getEnabledModules();
        boolean structureChanged = freshUi.isDark != lastDark
                || curDetailed != lastDetailed
                || curAnim != lastAnim
                || !curLang.equals(lastLang)
                || !curEnabled.equals(pageModuleIds);

        ui = freshUi;
        s = Strings.load(this);
        ui.applySystemBarColors(this);

        if (structureChanged) {
            rebuildShell();
        } else {
            updatePermissionPill();
            refreshAllPages();
            int wantIdx = pageModuleIds.indexOf(registry.getActiveTab());
            if (wantIdx >= 0 && wantIdx != pager.getCurrentPage()) {
                pager.setCurrentPage(wantIdx, false);
                updateTabTextStyles(wantIdx);
            }
        }

        IntentFilter filter = new IntentFilter(AdbPairingReceiver.ACTION_ADB_UPDATED);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(adbResultReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(adbResultReceiver, filter);
        }
        mdns.start();
    }

    @Override
    protected void onPause() {
        try {
            unregisterReceiver(adbResultReceiver);
        } catch (IllegalArgumentException ignored) {
        }
        mdns.stop();
        super.onPause();
    }

    private void applyInsets() {
        topChrome.setPadding(baseH + insetLeft, baseTop + insetTop, baseH + insetRight, ui.dp(8));
        for (LinearLayout col : pageColumns) {
            col.setPadding(baseH + insetLeft, ui.dp(4), baseH + insetRight, baseBottom + insetBottom);
        }
    }

    private void rebuildShell() {
        ui = new UiKit(this);
        s = Strings.load(this);
        lastDetailed = appPrefs.isDetailedMode();
        lastAnim = appPrefs.isAnimationsEnabled();
        lastLang = appPrefs.getLangMode();
        lastDark = ui.isDark;

        rootColumn.setBackgroundColor(ui.cBg);
        ui.applySystemBarColors(this);
        pager.setAnimationsEnabled(lastAnim);

        buildTopChrome();
        buildPagerPages();
        applyInsets();
    }

    private void buildTopChrome() {
        topChrome.removeAllViews();

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText(s.appTitle());
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 23);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(ui.cText);
        titleRow.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView helpBtn = ui.makePill(s.helpBtnLabel(), ui.cCardAlt, ui.cBorder, ui.cText);
        helpBtn.setClickable(true);
        helpBtn.setFocusable(true);
        helpBtn.setOnClickListener(v -> HelpActivity.launch(this, registry.getActiveTab(), lastAnim));
        LinearLayout.LayoutParams hlp = ui.wrapParams();
        hlp.rightMargin = ui.dp(6);
        titleRow.addView(helpBtn, hlp);

        TextView settingsBtn = ui.makePill(s.settingsBtnLabel(), ui.cCardAlt, ui.cBorder, ui.cText);
        settingsBtn.setClickable(true);
        settingsBtn.setFocusable(true);
        settingsBtn.setOnClickListener(v -> {
            startActivity(new Intent(this, SettingsActivity.class));
            if (!lastAnim) {
                overridePendingTransition(0, 0);
            }
        });
        titleRow.addView(settingsBtn, ui.wrapParams());
        topChrome.addView(titleRow, ui.marginBottom(ui.dp(lastDetailed ? 4 : 8)));

        if (lastDetailed) {
            TextView sub = new TextView(this);
            sub.setText(s.appSubtitleDetailed());
            sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            sub.setTextColor(ui.cSubtext);
            topChrome.addView(sub, ui.marginBottom(ui.dp(8)));
        }

        permRow = new LinearLayout(this);
        permRow.setOrientation(LinearLayout.HORIZONTAL);
        permPill = new TextView(this);
        permPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        permPill.setTypeface(Typeface.DEFAULT_BOLD);
        permPill.setPadding(ui.dp(11), ui.dp(5), ui.dp(11), ui.dp(5));
        permRow.addView(permPill, ui.wrapParams());
        topChrome.addView(permRow, ui.marginBottom(ui.dp(10)));
        updatePermissionPill();

        buildTabBar(registry.getEnabledModules());
    }

    private void updatePermissionPill() {
        if (permPill == null) return;
        boolean hasPerm = sys.hasWriteSecurePermission();
        String label = hasPerm
                ? (lastDetailed ? s.permGrantedDetailedPill() : s.permGrantedPill())
                : s.permMissingPill();
        permPill.setText(label);
        permPill.setTextColor(hasPerm ? ui.cSuccessText : ui.cDangerText);
        permPill.setBackground(ui.rippleRect(hasPerm ? ui.cSuccessBg : ui.cDangerBg, 0, ui.dp(20)));
        if (!hasPerm) {
            permPill.setClickable(true);
            permPill.setFocusable(true);
            ui.attachPressScale(permPill);
            permPill.setOnClickListener(v -> {
                if (!registry.isEnabled(ModuleRegistry.MOD_ADB)) {
                    registry.setEnabled(ModuleRegistry.MOD_ADB, true);
                    rebuildShell();
                }
                switchToModule(ModuleRegistry.MOD_ADB, true);
            });
        } else {
            permPill.setClickable(false);
            permPill.setFocusable(false);
            permPill.setOnClickListener(null);
            permPill.setOnTouchListener(null);
        }
    }

    private void buildTabBar(List<String> enabled) {
        tabLabels.clear();
        tabBarFrame = null;
        tabIndicator = null;
        if (enabled.size() <= 1) return;

        final int pad = ui.dp(4);
        tabBarFrame = new FrameLayout(this);
        tabBarFrame.setPadding(pad, pad, pad, pad);
        tabBarFrame.setBackground(ui.roundRect(ui.cCard, ui.cBorder, ui.dp(14)));

        tabIndicator = new View(this);
        tabIndicator.setBackground(ui.roundRect(ui.cAccent, 0, ui.dp(10)));
        tabBarFrame.addView(tabIndicator, new FrameLayout.LayoutParams(0, ui.dp(36)));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < enabled.size(); i++) {
            final int index = i;
            final String modId = enabled.get(i);
            TextView tab = new TextView(this);
            tab.setText(s.moduleLabel(modId));
            tab.setGravity(Gravity.CENTER);
            tab.setSingleLine(true);
            tab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            tab.setPadding(ui.dp(8), ui.dp(9), ui.dp(8), ui.dp(9));
            tab.setBackground(ui.rowRipple());
            tab.setClickable(true);
            tab.setFocusable(true);
            tab.setOnClickListener(v -> pager.setCurrentPage(index, true));
            row.addView(tab, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            tabLabels.add(tab);
        }
        tabBarFrame.addView(row, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        topChrome.addView(tabBarFrame, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final int count = enabled.size();
        tabBarFrame.post(() -> {
            if (tabBarFrame == null || tabIndicator == null || count <= 0) return;
            int innerW = Math.max(0, tabBarFrame.getWidth() - tabBarFrame.getPaddingLeft() - tabBarFrame.getPaddingRight());
            int tabW = innerW / count;
            ViewGroup.LayoutParams lp = tabIndicator.getLayoutParams();
            lp.width = tabW;
            lp.height = Math.max(ui.dp(36), row.getHeight());
            tabIndicator.setLayoutParams(lp);
            updateTabIndicator(pager.getCurrentPage(), 0f);
        });
    }

    private void updateTabIndicator(int position, float offset) {
        if (tabBarFrame == null || tabIndicator == null || tabLabels.isEmpty()) return;
        int innerW = Math.max(0, tabBarFrame.getWidth() - tabBarFrame.getPaddingLeft() - tabBarFrame.getPaddingRight());
        if (innerW <= 0) return;
        float tabW = innerW / (float) tabLabels.size();
        tabIndicator.setTranslationX((position + offset) * tabW);
    }

    private void updateTabTextStyles(int activeIdx) {
        for (int i = 0; i < tabLabels.size(); i++) {
            boolean sel = i == activeIdx;
            TextView tv = tabLabels.get(i);
            tv.setTextColor(sel ? Color.WHITE : ui.cSubtext);
            tv.setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        }
    }

    private void buildPagerPages() {
        pager.removeAllViews();
        pageModuleIds = new ArrayList<>(registry.getEnabledModules());
        pageScrolls.clear();
        pageColumns.clear();

        for (String modId : pageModuleIds) {
            ScrollView sv = new ScrollView(this);
            sv.setClipToPadding(false);
            sv.setFillViewport(true);
            sv.setVerticalScrollBarEnabled(false);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            sv.addView(col, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            pageScrolls.add(sv);
            pageColumns.add(col);
            pager.addView(sv, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        refreshAllPages();

        int targetIdx = pageModuleIds.indexOf(registry.getActiveTab());
        if (targetIdx < 0) targetIdx = 0;
        pager.setCurrentPage(targetIdx, false);
        updateTabTextStyles(targetIdx);
        updateTabIndicator(targetIdx, 0f);
    }

    private void refreshAllPages() {
        for (String modId : pageModuleIds) {
            refreshModulePage(modId);
        }
    }

    private void refreshModulePage(String modId) {
        int idx = pageModuleIds.indexOf(modId);
        if (idx < 0 || idx >= pageColumns.size()) return;
        final ScrollView sv = pageScrolls.get(idx);
        final LinearLayout col = pageColumns.get(idx);
        final int prevY = sv.getScrollY();

        col.removeAllViews();
        if (ModuleRegistry.MOD_PASSKEY.equals(modId)) {
            passkeyPanel.render(col, ui, s, lastDetailed);
        } else if (ModuleRegistry.MOD_ASSISTANT.equals(modId)) {
            assistantPanel.render(col, ui, s, lastDetailed);
        } else {
            adbPanel.render(col, ui, s, assistantStore.isXiaomiDevice(), lastDetailed);
        }

        if (prevY > 0) {
            sv.post(() -> sv.scrollTo(0, prevY));
        }
    }

    private void switchToModule(String modId, boolean smooth) {
        int idx = pageModuleIds.indexOf(modId);
        if (idx >= 0) {
            registry.setActiveTab(modId);
            pager.setCurrentPage(idx, smooth);
            updateTabTextStyles(idx);
        }
    }

    private void copyText(String label, String text, String message) {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(label, text));
            toast(message);
        }
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}

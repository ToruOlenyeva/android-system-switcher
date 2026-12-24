package io.github.toruolenyeva.sysswitcher.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import io.github.toruolenyeva.sysswitcher.Strings;
import io.github.toruolenyeva.sysswitcher.UiKit;
import io.github.toruolenyeva.sysswitcher.core.module.ModuleRegistry;
import io.github.toruolenyeva.sysswitcher.core.settings.AppPrefs;

import java.util.ArrayList;
import java.util.List;

/**
 * Full-screen solid-flat Help & FAQ page matching the app's native Day/Night chrome.
 */
public final class HelpActivity extends Activity {

    public static final String EXTRA_FOCUS_MODULE = "focus_module";

    private AppPrefs prefs;

    public static void launch(Activity from, String focusModuleId, boolean animEnabled) {
        Intent intent = new Intent(from, HelpActivity.class);
        if (focusModuleId != null) {
            intent.putExtra(EXTRA_FOCUS_MODULE, focusModuleId);
        }
        from.startActivity(intent);
        if (!animEnabled) {
            from.overridePendingTransition(0, 0);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        super.onCreate(savedInstanceState);

        prefs = new AppPrefs(this);
        UiKit ui = new UiKit(this);
        Strings s = Strings.load(this);
        String focusModuleId = getIntent() != null ? getIntent().getStringExtra(EXTRA_FOCUS_MODULE) : null;

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(ui.cBg);
        sv.setClipToPadding(false);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        sv.addView(col, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final int baseH = ui.dp(16);
        final int baseTop = ui.dp(12);
        final int baseBottom = ui.dp(28);
        col.setPadding(baseH, baseTop, baseH, baseBottom);

        sv.setOnApplyWindowInsetsListener((v, insets) -> {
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
            col.setPadding(baseH + left, baseTop + top, baseH + right, baseBottom + bottom);
            return insets;
        });

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, ui.dp(16));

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
        header.addView(back, blp);

        TextView title = new TextView(this);
        title.setText(s.helpFaqTitle());
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(ui.cText);
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(header);

        List<String> order = new ArrayList<>();
        if (focusModuleId != null && ModuleRegistry.ALL_MODULES.contains(focusModuleId)) {
            order.add(focusModuleId);
        }
        for (String id : ModuleRegistry.ALL_MODULES) {
            if (!order.contains(id)) order.add(id);
        }

        for (int i = 0; i < order.size(); i++) {
            String id = order.get(i);
            LinearLayout card = ui.makeCard(ui.cCard, ui.cBorder);

            TextView heading = new TextView(this);
            heading.setText(s.faqSectionTitle(id));
            heading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            heading.setTypeface(Typeface.DEFAULT_BOLD);
            heading.setTextColor(ui.cText);
            card.addView(heading, ui.marginBottom(ui.dp(10)));

            String[] items = s.faqItems(id);
            for (int j = 0; j < items.length; j += 2) {
                TextView q = new TextView(this);
                q.setText("● " + items[j]);
                q.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                q.setTypeface(Typeface.DEFAULT_BOLD);
                q.setTextColor(ui.cText);
                q.setPadding(0, j == 0 ? 0 : ui.dp(10), 0, ui.dp(3));
                card.addView(q);

                TextView a = new TextView(this);
                a.setText(items[j + 1]);
                a.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                a.setTextColor(ui.cSubtext);
                a.setLineSpacing(ui.dp(3), 1f);
                card.addView(a);
            }

            col.addView(card, ui.marginBottom(i < order.size() - 1 ? ui.dp(12) : 0));
        }

        setContentView(sv);
        ui.applySystemBarColors(this);
    }

    @Override
    public void finish() {
        super.finish();
        if (prefs != null && !prefs.isAnimationsEnabled()) {
            overridePendingTransition(0, 0);
        }
    }
}

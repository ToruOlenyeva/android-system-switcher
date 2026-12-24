package io.github.toruolenyeva.sysswitcher;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsetsController;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import io.github.toruolenyeva.sysswitcher.core.settings.AppPrefs;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Programmatic solid-flat UI palette, reusable row builders, and system-bar styling without third-party dependencies.
 */
public final class UiKit {

    private final Context ctx;
    public final boolean isDark;
    public final boolean animEnabled;
    public final int cBg;
    public final int cCard;
    public final int cCardAlt;
    public final int cBorder;
    public final int cText;
    public final int cSubtext;
    public final int cAccent = Color.parseColor("#1677FF");
    public final int cSuccessBg;
    public final int cSuccessText;
    public final int cDangerBg;
    public final int cDangerText;
    public final int cWarnBg;
    public final int cWarnText;
    public final int cPrimaryBadgeBg;
    public final int cSwitchTrackOff;
    public final int cRipple;

    public UiKit(Context ctx) {
        this.ctx = ctx;
        int nightFlags = ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        this.isDark = nightFlags == Configuration.UI_MODE_NIGHT_YES;
        this.animEnabled = new AppPrefs(ctx).isAnimationsEnabled();
        if (isDark) {
            cBg = Color.parseColor("#000000");
            cCard = Color.parseColor("#1C1C1E");
            cCardAlt = Color.parseColor("#262629");
            cBorder = Color.parseColor("#2C2C2E");
            cText = Color.parseColor("#F2F2F7");
            cSubtext = Color.parseColor("#8E8E93");
            cSuccessBg = Color.parseColor("#112E1D");
            cSuccessText = Color.parseColor("#52C41A");
            cDangerBg = Color.parseColor("#311518");
            cDangerText = Color.parseColor("#FF6B6B");
            cWarnBg = Color.parseColor("#332611");
            cWarnText = Color.parseColor("#FAAD14");
            cPrimaryBadgeBg = Color.parseColor("#112645");
            cSwitchTrackOff = Color.parseColor("#3A3A3C");
            cRipple = Color.parseColor("#24FFFFFF");
        } else {
            cBg = Color.parseColor("#F5F6F8");
            cCard = Color.parseColor("#FFFFFF");
            cCardAlt = Color.parseColor("#F0F2F5");
            cBorder = Color.parseColor("#E5E7EB");
            cText = Color.parseColor("#1A1A1A");
            cSubtext = Color.parseColor("#6B7280");
            cSuccessBg = Color.parseColor("#EAF7EE");
            cSuccessText = Color.parseColor("#1E8E3E");
            cDangerBg = Color.parseColor("#FDEDED");
            cDangerText = Color.parseColor("#D93025");
            cWarnBg = Color.parseColor("#FFF7E6");
            cWarnText = Color.parseColor("#D46B08");
            cPrimaryBadgeBg = Color.parseColor("#E6F4FF");
            cSwitchTrackOff = Color.parseColor("#D1D5DB");
            cRipple = Color.parseColor("#18000000");
        }
    }

    @SuppressWarnings("deprecation")
    public void applySystemBarColors(Activity activity) {
        Window window = activity.getWindow();
        if (window == null) return;
        View decor = window.getDecorView();
        window.setStatusBarColor(cBg);
        window.setNavigationBarColor(cBg);
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController ctrl = decor.getWindowInsetsController();
            if (ctrl != null) {
                int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                ctrl.setSystemBarsAppearance(isDark ? 0 : mask, mask);
            }
        } else {
            int flags = decor.getSystemUiVisibility();
            if (isDark) {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            } else {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            }
            decor.setSystemUiVisibility(flags);
        }
    }

    public LinearLayout makeCard(int bgColor, int strokeColor) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.setBackground(roundRect(bgColor, strokeColor, dp(16)));
        card.setClipChildren(true);
        card.setClipToPadding(true);
        return card;
    }

    public TextView makeFoldHeader(String label) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(cText);
        tv.setBackground(rippleRect(Color.TRANSPARENT, 0, dp(10)));
        tv.setPadding(dp(6), dp(6), dp(6), dp(6));
        tv.setClickable(true);
        tv.setFocusable(true);
        return tv;
    }

    public TextView makeActionChip(String text, int bgColor, int textColor) {
        TextView btn = new TextView(ctx);
        btn.setText(text);
        btn.setGravity(Gravity.CENTER);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setTextColor(textColor);
        btn.setPadding(dp(12), dp(11), dp(12), dp(11));
        btn.setBackground(rippleRect(bgColor, 0, dp(12)));
        btn.setClickable(true);
        btn.setFocusable(true);
        attachPressScale(btn);
        return btn;
    }

    public TextView makePill(String text, int bgColor, int strokeColor, int textColor) {
        TextView pill = new TextView(ctx);
        pill.setText(text);
        pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        pill.setTypeface(Typeface.DEFAULT_BOLD);
        pill.setTextColor(textColor);
        pill.setPadding(dp(11), dp(6), dp(11), dp(6));
        pill.setBackground(rippleRect(bgColor, strokeColor, dp(20)));
        attachPressScale(pill);
        return pill;
    }

    @SuppressLint("ClickableViewAccessibility")
    public void attachPressScale(View v) {
        if (!animEnabled) {
            v.setOnTouchListener(null);
            v.setScaleX(1f);
            v.setScaleY(1f);
            return;
        }
        v.setOnTouchListener((view, event) -> {
            if (!view.isEnabled() || !view.isClickable()) return false;
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(80).start();
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
            }
            return false;
        });
    }

    public void animateExpandCollapse(final View body, final boolean expand) {
        Object prev = body.getTag();
        if (prev instanceof ValueAnimator) {
            ((ValueAnimator) prev).cancel();
            body.setTag(null);
        }

        final ViewGroup.LayoutParams lp = body.getLayoutParams();
        if (!animEnabled) {
            lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            body.setLayoutParams(lp);
            body.setAlpha(1f);
            body.setVisibility(expand ? View.VISIBLE : View.GONE);
            return;
        }

        final int startHeight;
        final int targetHeight;
        if (expand) {
            View parent = body.getParent() instanceof View ? (View) body.getParent() : null;
            int availW = parent != null
                    ? Math.max(0, parent.getWidth() - parent.getPaddingLeft() - parent.getPaddingRight())
                    : 0;
            if (availW <= 0) {
                availW = ctx.getResources().getDisplayMetrics().widthPixels - dp(60);
            }
            int wSpec = View.MeasureSpec.makeMeasureSpec(availW, View.MeasureSpec.EXACTLY);
            int hSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
            body.measure(wSpec, hSpec);
            targetHeight = body.getMeasuredHeight();
            startHeight = body.getVisibility() == View.VISIBLE ? body.getHeight() : 0;
            lp.height = startHeight;
            body.setLayoutParams(lp);
            body.setAlpha(startHeight > 0 ? body.getAlpha() : 0f);
            body.setVisibility(View.VISIBLE);
        } else {
            startHeight = body.getVisibility() == View.VISIBLE ? body.getHeight() : 0;
            if (startHeight <= 0) {
                lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                body.setLayoutParams(lp);
                body.setAlpha(1f);
                body.setVisibility(View.GONE);
                return;
            }
            targetHeight = 0;
        }

        ValueAnimator anim = ValueAnimator.ofInt(startHeight, targetHeight);
        anim.setDuration(expand ? 200 : 180);
        anim.setInterpolator(new DecelerateInterpolator(1.5f));
        anim.addUpdateListener(va -> {
            lp.height = (Integer) va.getAnimatedValue();
            body.setLayoutParams(lp);
            float frac = va.getAnimatedFraction();
            body.setAlpha(expand ? frac : (1f - frac));
            body.requestLayout();
        });
        final boolean[] canceled = {false};
        anim.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationCancel(Animator animation) {
                canceled[0] = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                body.setTag(null);
                if (canceled[0]) return;
                if (!expand) {
                    body.setVisibility(View.GONE);
                }
                lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                body.setLayoutParams(lp);
                body.setAlpha(1f);
            }
        });
        body.setTag(anim);
        anim.start();
    }

    public static Set<String> findDuplicateStrings(List<String> values) {
        Set<String> seen = new HashSet<>();
        Set<String> dups = new HashSet<>();
        if (values == null) return dups;
        for (String v : values) {
            if (v == null || v.isEmpty()) continue;
            if (!seen.add(v)) {
                dups.add(v);
            }
        }
        return dups;
    }

    public static Set<String> findDuplicatePackages(List<String> pkgs) {
        return findDuplicateStrings(pkgs);
    }

    public static String formatServiceSubtitle(String pkg, ComponentName cn, Set<String> duplicatePkgs) {
        if (pkg == null) return "";
        if (cn != null && duplicatePkgs != null && duplicatePkgs.contains(pkg)) {
            String shortStr = cn.flattenToShortString();
            int slash = shortStr.indexOf('/');
            if (slash >= 0) {
                String cls = shortStr.substring(slash + 1);
                int dot = cls.lastIndexOf('.');
                String simple = dot >= 0 && dot < cls.length() - 1 ? cls.substring(dot + 1) : cls;
                return pkg + " / " + simple;
            }
        }
        return pkg;
    }

    public void addSectionHeader(LinearLayout parent, String titleText, String rightText) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(4), 0, dp(4), dp(8));

        TextView left = new TextView(ctx);
        left.setText(titleText);
        left.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        left.setTypeface(Typeface.DEFAULT_BOLD);
        left.setTextColor(cSubtext);
        row.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (!TextUtils.isEmpty(rightText)) {
            TextView right = new TextView(ctx);
            right.setText(rightText);
            right.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            right.setTextColor(cSubtext);
            row.addView(right);
        }

        parent.addView(row);
    }

    public void addRadioRow(
            LinearLayout parent,
            Drawable icon,
            String title,
            String subtitle,
            boolean selected,
            boolean isFirst,
            View.OnClickListener onClick) {

        if (!isFirst) {
            parent.addView(makeDivider());
        }

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(12), dp(14), dp(12));
        row.setBackground(rowRipple());
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(onClick);

        if (icon != null) {
            ImageView iv = new ImageView(ctx);
            iv.setImageDrawable(icon);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(34), dp(34));
            ilp.rightMargin = dp(12);
            row.addView(iv, ilp);
        } else {
            TextView placeholder = new TextView(ctx);
            placeholder.setText("∅");
            placeholder.setGravity(Gravity.CENTER);
            placeholder.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            placeholder.setTextColor(cSubtext);
            placeholder.setBackground(roundRect(cCardAlt, 0, dp(10)));
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(34), dp(34));
            ilp.rightMargin = dp(12);
            row.addView(placeholder, ilp);
        }

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvTitle.setTextColor(selected ? cAccent : cText);
        if (selected) tvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        textCol.addView(tvTitle);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView tvSub = new TextView(ctx);
            tvSub.setText(subtitle);
            tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            tvSub.setTextColor(cSubtext);
            tvSub.setSingleLine(true);
            tvSub.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            textCol.addView(tvSub);
        }

        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.rightMargin = dp(10);
        row.addView(textCol, tlp);

        TextView radio = new TextView(ctx);
        radio.setGravity(Gravity.CENTER);
        radio.setText(selected ? "✓" : "");
        radio.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        radio.setTypeface(Typeface.DEFAULT_BOLD);
        radio.setTextColor(Color.WHITE);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        if (selected) {
            circle.setColor(cAccent);
        } else {
            circle.setColor(Color.TRANSPARENT);
            circle.setStroke(dp(1), cSubtext);
        }
        radio.setBackground(circle);
        row.addView(radio, new LinearLayout.LayoutParams(dp(22), dp(22)));

        parent.addView(row);
    }

    public View makeDivider() {
        View d = new View(ctx);
        d.setBackgroundColor(cBorder);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1);
        lp.leftMargin = dp(60);
        lp.rightMargin = dp(14);
        d.setLayoutParams(lp);
        return d;
    }

    public GradientDrawable roundRect(int fillColor, int strokeColor, int radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setCornerRadius(radiusPx);
        gd.setColor(fillColor);
        if (strokeColor != 0) {
            gd.setStroke(1, strokeColor);
        }
        return gd;
    }

    public Drawable rippleRect(int fillColor, int strokeColor, int radiusPx) {
        GradientDrawable content = roundRect(fillColor, strokeColor, radiusPx);
        GradientDrawable mask = roundRect(Color.WHITE, 0, radiusPx);
        return new RippleDrawable(ColorStateList.valueOf(cRipple), content, mask);
    }

    public Drawable rowRipple() {
        GradientDrawable mask = roundRect(Color.WHITE, 0, 0);
        return new RippleDrawable(ColorStateList.valueOf(cRipple), null, mask);
    }

    public LinearLayout.LayoutParams marginBottom(int px) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = px;
        return lp;
    }

    public LinearLayout.LayoutParams wrapParams() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    public static void launchSettingsNewTask(Activity activity, Intent intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (activity.isInMultiWindowMode()) {
            intent.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT);
        }
        activity.startActivity(intent);
    }

    public int dp(int v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, ctx.getResources().getDisplayMetrics()));
    }
}

package io.github.toruolenyeva.sysswitcher.core.settings;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Shared user preferences for UI animations, compact/detailed display mode, and language.
 */
public final class AppPrefs {

    public static final String PREF_ANIMATIONS = "ui_animations_enabled";
    public static final String PREF_DETAILED_MODE = "ui_detailed_mode";
    public static final String PREF_LANG = "ui_lang";

    public static final String LANG_AUTO = "auto";
    public static final String LANG_ZH = "zh";
    public static final String LANG_EN = "en";

    private final SharedPreferences prefs;

    public AppPrefs(Context ctx) {
        this.prefs = ctx.getApplicationContext()
                .getSharedPreferences(SystemSettingsHelper.PREFS_NAME, Context.MODE_PRIVATE);
    }

    public boolean isAnimationsEnabled() {
        return prefs.getBoolean(PREF_ANIMATIONS, true);
    }

    public void setAnimationsEnabled(boolean enabled) {
        prefs.edit().putBoolean(PREF_ANIMATIONS, enabled).apply();
    }

    public boolean isDetailedMode() {
        return prefs.getBoolean(PREF_DETAILED_MODE, false);
    }

    public void setDetailedMode(boolean detailed) {
        prefs.edit().putBoolean(PREF_DETAILED_MODE, detailed).apply();
    }

    public String getLangMode() {
        String mode = prefs.getString(PREF_LANG, LANG_AUTO);
        if (LANG_ZH.equals(mode) || LANG_EN.equals(mode)) {
            return mode;
        }
        return LANG_AUTO;
    }

    public void setLangMode(String mode) {
        String normalized = (LANG_ZH.equals(mode) || LANG_EN.equals(mode)) ? mode : LANG_AUTO;
        prefs.edit().putString(PREF_LANG, normalized).apply();
    }
}

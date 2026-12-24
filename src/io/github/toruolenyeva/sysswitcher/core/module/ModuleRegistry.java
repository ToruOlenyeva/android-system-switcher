package io.github.toruolenyeva.sysswitcher.core.module;

import android.content.Context;
import android.content.SharedPreferences;

import io.github.toruolenyeva.sysswitcher.core.settings.SystemSettingsHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Registry and persistence for on-demand toggleable built-in modules.
 */
public final class ModuleRegistry {

    public static final String MOD_PASSKEY = "passkey";
    public static final String MOD_ASSISTANT = "assistant";
    public static final String MOD_ADB = "wireless_adb";

    private static final String PREF_ENABLED_PREFIX = "mod_enabled_";
    private static final String PREF_ACTIVE_TAB = "active_tab";

    public static final List<String> ALL_MODULES = Collections.unmodifiableList(Arrays.asList(
            MOD_PASSKEY,
            MOD_ASSISTANT,
            MOD_ADB
    ));

    private final SharedPreferences prefs;

    public ModuleRegistry(Context ctx) {
        this.prefs = ctx.getApplicationContext()
                .getSharedPreferences(SystemSettingsHelper.PREFS_NAME, Context.MODE_PRIVATE);
    }

    public boolean isEnabled(String moduleId) {
        return prefs.getBoolean(PREF_ENABLED_PREFIX + moduleId, true);
    }

    /**
     * Toggles a module's visibility. Always preserves at least one enabled module.
     *
     * @return true if updated, false if blocked because it is the last enabled module.
     */
    public boolean setEnabled(String moduleId, boolean enabled) {
        if (!enabled) {
            List<String> current = getEnabledModules();
            if (current.size() <= 1 && current.contains(moduleId)) {
                return false;
            }
        }
        prefs.edit().putBoolean(PREF_ENABLED_PREFIX + moduleId, enabled).apply();
        if (!enabled && moduleId.equals(getActiveTab())) {
            List<String> remaining = getEnabledModules();
            if (!remaining.isEmpty()) {
                setActiveTab(remaining.get(0));
            }
        }
        return true;
    }

    public List<String> getEnabledModules() {
        List<String> enabled = new ArrayList<>();
        for (String id : ALL_MODULES) {
            if (isEnabled(id)) {
                enabled.add(id);
            }
        }
        if (enabled.isEmpty()) {
            enabled.add(MOD_PASSKEY);
        }
        return enabled;
    }

    public String getActiveTab() {
        String saved = prefs.getString(PREF_ACTIVE_TAB, MOD_PASSKEY);
        List<String> enabled = getEnabledModules();
        if (enabled.contains(saved)) {
            return saved;
        }
        return enabled.get(0);
    }

    public void setActiveTab(String moduleId) {
        prefs.edit().putString(PREF_ACTIVE_TAB, moduleId).apply();
    }
}

package io.github.toruolenyeva.sysswitcher.core.settings;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.provider.Settings;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Shared Settings.Secure / Settings.System read-write and ComponentName helpers.
 */
public final class SystemSettingsHelper {

    public static final String PERM_WRITE_SECURE = "android.permission.WRITE_SECURE_SETTINGS";
    public static final String PREFS_NAME = "sys_switcher_state";

    private final Context ctx;

    public SystemSettingsHelper(Context ctx) {
        this.ctx = ctx.getApplicationContext();
    }

    public boolean hasWriteSecurePermission() {
        return ctx.checkSelfPermission(PERM_WRITE_SECURE) == PackageManager.PERMISSION_GRANTED;
    }

    public String readSecure(String key) {
        try {
            return Settings.Secure.getString(ctx.getContentResolver(), key);
        } catch (Exception e) {
            return null;
        }
    }

    public String readSystem(String key) {
        try {
            return Settings.System.getString(ctx.getContentResolver(), key);
        } catch (Exception e) {
            return null;
        }
    }

    public WriteStatus writeSecure(String key, String value) {
        if (!hasWriteSecurePermission()) {
            return WriteStatus.missingPermission();
        }
        try {
            boolean ok = Settings.Secure.putString(ctx.getContentResolver(), key, value);
            return ok ? WriteStatus.success() : WriteStatus.failure(key, false);
        } catch (SecurityException se) {
            return WriteStatus.failure(se.getMessage(), true);
        } catch (Exception e) {
            return WriteStatus.failure(e.getMessage(), false);
        }
    }

    public boolean isServiceValid(ComponentName cn) {
        if (cn == null) return false;
        try {
            ctx.getPackageManager().getServiceInfo(cn, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    public static ComponentName parseComponent(String raw) {
        if (raw == null) return null;
        String t = raw.trim();
        if (t.isEmpty()) return null;
        return ComponentName.unflattenFromString(t);
    }

    public static Set<ComponentName> parseComponentSet(String raw) {
        Set<ComponentName> set = new LinkedHashSet<>();
        if (raw == null || raw.trim().isEmpty()) return set;
        for (String token : raw.split(":")) {
            ComponentName cn = parseComponent(token);
            if (cn != null) set.add(cn);
        }
        return set;
    }

    public static String joinComponents(Set<ComponentName> set) {
        if (set == null || set.isEmpty()) return null;
        StringBuilder sb = new StringBuilder();
        for (ComponentName cn : set) {
            if (sb.length() > 0) sb.append(':');
            sb.append(cn.flattenToString());
        }
        return sb.toString();
    }

    public static String valueOrNull(String v) {
        return v == null ? "<null>" : (v.isEmpty() ? "<empty>" : v);
    }

    public static final class WriteStatus {
        public final boolean ok;
        public final boolean missingPerm;
        public final boolean securityError;
        public final String detail;

        private WriteStatus(boolean ok, boolean missingPerm, boolean securityError, String detail) {
            this.ok = ok;
            this.missingPerm = missingPerm;
            this.securityError = securityError;
            this.detail = detail != null ? detail : "";
        }

        public static WriteStatus success() {
            return new WriteStatus(true, false, false, "");
        }

        public static WriteStatus missingPermission() {
            return new WriteStatus(false, true, false, "");
        }

        public static WriteStatus failure(String detail, boolean securityError) {
            return new WriteStatus(false, false, securityError, detail);
        }
    }
}

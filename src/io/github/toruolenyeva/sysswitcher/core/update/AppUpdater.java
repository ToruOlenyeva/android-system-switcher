package io.github.toruolenyeva.sysswitcher.core.update;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.widget.Toast;

import io.github.toruolenyeva.sysswitcher.Strings;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Manual-only GitHub Releases update checker and system DownloadManager APK installer.
 * Never makes any background or automatic network request.
 */
public final class AppUpdater {

    public static final String REPO_URL = "https://github.com/ToruOlenyeva/android-system-switcher";
    public static final String RELEASES_URL = REPO_URL + "/releases";
    private static final String API_LATEST_RELEASE =
            "https://api.github.com/repos/ToruOlenyeva/android-system-switcher/releases/latest";

    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();

    public enum Status {
        UPDATE_AVAILABLE,
        UP_TO_DATE,
        NO_RELEASE,
        ERROR
    }

    public static final class CheckResult {
        public final Status status;
        public final String currentVersion;
        public final String latestTag;
        public final String releaseNotes;
        public final String htmlUrl;
        public final String apkUrl;
        public final String apkName;
        public final String errorMsg;

        public CheckResult(
                Status status,
                String currentVersion,
                String latestTag,
                String releaseNotes,
                String htmlUrl,
                String apkUrl,
                String apkName,
                String errorMsg) {
            this.status = status;
            this.currentVersion = currentVersion;
            this.latestTag = latestTag;
            this.releaseNotes = releaseNotes;
            this.htmlUrl = htmlUrl;
            this.apkUrl = apkUrl;
            this.apkName = apkName;
            this.errorMsg = errorMsg;
        }
    }

    public interface Callback {
        void onResult(CheckResult result);
    }

    private AppUpdater() {
    }

    public static String getCurrentVersion(Context ctx) {
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            return pi.versionName != null ? pi.versionName : "0.0.0";
        } catch (Exception e) {
            return "0.0.0";
        }
    }

    public static void checkForUpdate(Activity activity, Callback callback) {
        final String currentVer = getCurrentVersion(activity);
        EXEC.execute(() -> {
            CheckResult result = fetchLatestRelease(currentVer);
            activity.runOnUiThread(() -> {
                if (!activity.isFinishing() && !activity.isDestroyed()) {
                    callback.onResult(result);
                }
            });
        });
    }

    private static CheckResult fetchLatestRelease(String currentVer) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(API_LATEST_RELEASE);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            conn.setRequestProperty("User-Agent", "SystemSwitcher/" + currentVer);

            int code = conn.getResponseCode();
            if (code == 404) {
                return new CheckResult(Status.NO_RELEASE, currentVer, "", "", RELEASES_URL, "", "", "");
            }
            if (code < 200 || code >= 300) {
                return new CheckResult(Status.ERROR, currentVer, "", "", RELEASES_URL, "", "", "HTTP " + code);
            }

            String body = readStream(conn.getInputStream());
            JSONObject json = new JSONObject(body);
            String tag = json.optString("tag_name", "").trim();
            String notes = json.optString("body", "").trim();
            String htmlUrl = json.optString("html_url", RELEASES_URL).trim();
            if (htmlUrl.isEmpty()) htmlUrl = RELEASES_URL;

            String apkUrl = "";
            String apkName = "";
            JSONArray assets = json.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject asset = assets.optJSONObject(i);
                    if (asset == null) continue;
                    String name = asset.optString("name", "");
                    if (name.toLowerCase(java.util.Locale.ROOT).endsWith(".apk")) {
                        apkUrl = asset.optString("browser_download_url", "");
                        apkName = name;
                        break;
                    }
                }
            }

            if (tag.isEmpty()) {
                return new CheckResult(Status.NO_RELEASE, currentVer, "", "", htmlUrl, "", "", "");
            }
            if (compareVersions(tag, currentVer) > 0) {
                return new CheckResult(Status.UPDATE_AVAILABLE, currentVer, tag, notes, htmlUrl, apkUrl, apkName, "");
            }
            return new CheckResult(Status.UP_TO_DATE, currentVer, tag, notes, htmlUrl, apkUrl, apkName, "");
        } catch (Exception e) {
            return new CheckResult(Status.ERROR, currentVer, "", "", RELEASES_URL, "", "",
                    e.getClass().getSimpleName() + (e.getMessage() != null ? (": " + e.getMessage()) : ""));
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public static int compareVersions(String remote, String local) {
        int[] r = parseSemver(remote);
        int[] l = parseSemver(local);
        int max = Math.max(r.length, l.length);
        for (int i = 0; i < max; i++) {
            int rv = i < r.length ? r[i] : 0;
            int lv = i < l.length ? l[i] : 0;
            if (rv != lv) return Integer.compare(rv, lv);
        }
        return 0;
    }

    private static int[] parseSemver(String raw) {
        if (raw == null) return new int[]{0};
        String s = raw.trim();
        if (s.startsWith("v") || s.startsWith("V")) {
            s = s.substring(1);
        }
        int dash = s.indexOf('-');
        if (dash >= 0) s = s.substring(0, dash);
        int plus = s.indexOf('+');
        if (plus >= 0) s = s.substring(0, plus);
        String[] parts = s.split("\\.");
        int[] nums = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                nums[i] = Integer.parseInt(parts[i].trim());
            } catch (NumberFormatException ignored) {
                nums[i] = 0;
            }
        }
        return nums;
    }

    public static void downloadAndInstallApk(Activity activity, String apkUrl, String apkName, Strings s) {
        if (apkUrl == null || apkUrl.trim().isEmpty()) {
            openBrowser(activity, RELEASES_URL, s);
            return;
        }
        if (Build.VERSION.SDK_INT >= 26 && !activity.getPackageManager().canRequestPackageInstalls()) {
            Toast.makeText(activity, s.updateInstallPermHint(), Toast.LENGTH_LONG).show();
            try {
                Intent permIntent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + activity.getPackageName()));
                permIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                activity.startActivity(permIntent);
            } catch (Exception e) {
                openBrowser(activity, RELEASES_URL, s);
            }
            return;
        }

        final Context appCtx = activity.getApplicationContext();
        final String safeName = sanitizeApkName(apkName);
        try {
            DownloadManager dm = (DownloadManager) appCtx.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) {
                openBrowser(activity, apkUrl, s);
                return;
            }

            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(apkUrl));
            req.setTitle(safeName);
            req.setDescription(s.appTitle());
            req.setMimeType("application/vnd.android.package-archive");
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalFilesDir(appCtx, Environment.DIRECTORY_DOWNLOADS, safeName);

            final long downloadId = dm.enqueue(req);
            Toast.makeText(activity, s.updateDownloadingToast(), Toast.LENGTH_SHORT).show();

            final BroadcastReceiver receiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    long finishedId = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L);
                    if (finishedId != downloadId) return;
                    try {
                        appCtx.unregisterReceiver(this);
                    } catch (IllegalArgumentException ignored) {
                    }
                    try {
                        Uri fileUri = dm.getUriForDownloadedFile(downloadId);
                        if (fileUri == null) {
                            Toast.makeText(appCtx, s.updateDownloadFailedToast(), Toast.LENGTH_LONG).show();
                            return;
                        }
                        Intent install = new Intent(Intent.ACTION_VIEW);
                        install.setDataAndType(fileUri, "application/vnd.android.package-archive");
                        install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                        appCtx.startActivity(install);
                    } catch (Exception e) {
                        Toast.makeText(appCtx, s.updateDownloadFailedToast(), Toast.LENGTH_LONG).show();
                    }
                }
            };
            IntentFilter filter = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
            if (Build.VERSION.SDK_INT >= 33) {
                appCtx.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
            } else {
                appCtx.registerReceiver(receiver, filter);
            }
        } catch (Exception e) {
            openBrowser(activity, apkUrl, s);
        }
    }

    public static void openBrowser(Activity activity, String url, Strings s) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(activity, s.pickerFailedToast(e.getClass().getSimpleName()), Toast.LENGTH_SHORT).show();
        }
    }

    private static String sanitizeApkName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "system-switcher-update.apk";
        }
        String clean = name.replaceAll("[^A-Za-z0-9._-]", "_");
        return clean.toLowerCase(java.util.Locale.ROOT).endsWith(".apk") ? clean : (clean + ".apk");
    }

    private static String readStream(InputStream is) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString();
    }
}

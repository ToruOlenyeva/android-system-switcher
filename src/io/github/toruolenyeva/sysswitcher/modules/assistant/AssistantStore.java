package io.github.toruolenyeva.sysswitcher.modules.assistant;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ServiceInfo;
import android.content.res.XmlResourceParser;
import android.graphics.drawable.Drawable;
import android.os.Build;

import io.github.toruolenyeva.sysswitcher.Strings;
import io.github.toruolenyeva.sysswitcher.core.settings.SystemSettingsHelper;

import org.xmlpull.v1.XmlPullParser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Discovers installed VoiceInteractionService and RecognitionService components,
 * adapts HyperOS-specific power-key/OneKeyClean protections to Xiaomi devices only,
 * and falls back cleanly to generic AOSP assistant role commands on other brands.
 */
public final class AssistantStore {

    public static final String ACTION_VOICE_INTERACTION = "android.service.voice.VoiceInteractionService";
    public static final String ACTION_RECOGNITION = "android.speech.RecognitionService";
    public static final String META_VOICE_INTERACTION = "android.voice_interaction";

    public static final String KEY_VOICE_INTERACTION = "voice_interaction_service";
    public static final String KEY_VOICE_RECOGNITION = "voice_recognition_service";
    public static final String KEY_ASSISTANT = "assistant";
    public static final String KEY_SYS_LONG_PRESS_POWER = "long_press_power_key";
    public static final String KEY_SYS_LONG_PRESS_XIAOAI = "long_press_power_launch_xiaoai";

    public static final String XIAOAI_PKG = "com.miui.voiceassist";
    public static final String XIAOAI_SPEECH_PKG = "com.xiaomi.mibrain.speech";
    public static final String XIAOAI_RECOGNITION = "com.xiaomi.mibrain.speech/.asr.AsrService";

    private static final String ANDROID_NS = "http://schemas.android.com/apk/res/android";

    private final Context ctx;
    private final SystemSettingsHelper sys;

    public static final class AssistantItem {
        public final ComponentName component;
        public final String packageName;
        public final String label;
        public final Drawable icon;
        public final ComponentName declaredRecognition;

        public AssistantItem(
                ComponentName component,
                String packageName,
                String label,
                Drawable icon,
                ComponentName declaredRecognition) {
            this.component = component;
            this.packageName = packageName;
            this.label = label;
            this.icon = icon;
            this.declaredRecognition = declaredRecognition;
        }
    }

    public static final class AssistantSnapshot {
        public final boolean hasPermission;
        public final boolean isXiaomiDevice;
        public final ComponentName voiceInteractionCn;
        public final ComponentName voiceRecognitionCn;
        public final ComponentName assistantCn;
        public final String rawVoiceInteraction;
        public final String rawVoiceRecognition;
        public final String rawAssistant;
        public final String rawPowerKey;
        public final String rawPowerXiaoAi;
        public final boolean oneKeyCleanRisk;
        public final boolean powerKeyHijacked;

        public AssistantSnapshot(
                boolean hasPermission,
                boolean isXiaomiDevice,
                ComponentName voiceInteractionCn,
                ComponentName voiceRecognitionCn,
                ComponentName assistantCn,
                String rawVoiceInteraction,
                String rawVoiceRecognition,
                String rawAssistant,
                String rawPowerKey,
                String rawPowerXiaoAi,
                boolean oneKeyCleanRisk,
                boolean powerKeyHijacked) {
            this.hasPermission = hasPermission;
            this.isXiaomiDevice = isXiaomiDevice;
            this.voiceInteractionCn = voiceInteractionCn;
            this.voiceRecognitionCn = voiceRecognitionCn;
            this.assistantCn = assistantCn;
            this.rawVoiceInteraction = rawVoiceInteraction;
            this.rawVoiceRecognition = rawVoiceRecognition;
            this.rawAssistant = rawAssistant;
            this.rawPowerKey = rawPowerKey;
            this.rawPowerXiaoAi = rawPowerXiaoAi;
            this.oneKeyCleanRisk = oneKeyCleanRisk;
            this.powerKeyHijacked = powerKeyHijacked;
        }
    }

    public static final class Result {
        public final boolean ok;
        public final String message;

        public Result(boolean ok, String message) {
            this.ok = ok;
            this.message = message;
        }
    }

    public AssistantStore(Context ctx) {
        this.ctx = ctx.getApplicationContext();
        this.sys = new SystemSettingsHelper(this.ctx);
    }

    public boolean isXiaomiDevice() {
        String mfr = Build.MANUFACTURER != null ? Build.MANUFACTURER.toLowerCase(Locale.ROOT) : "";
        String brand = Build.BRAND != null ? Build.BRAND.toLowerCase(Locale.ROOT) : "";
        if (mfr.contains("xiaomi") || mfr.contains("redmi") || mfr.contains("poco")
                || brand.contains("xiaomi") || brand.contains("redmi") || brand.contains("poco")) {
            return true;
        }
        if (sys.readSystem(KEY_SYS_LONG_PRESS_POWER) != null) {
            return true;
        }
        try {
            ctx.getPackageManager().getPackageInfo(XIAOAI_PKG, 0);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    public List<AssistantItem> queryVoiceAssistants() {
        return queryServices(ACTION_VOICE_INTERACTION, true);
    }

    public List<AssistantItem> queryRecognitionServices() {
        return queryServices(ACTION_RECOGNITION, false);
    }

    public AssistantSnapshot loadSnapshot() {
        boolean isXiaomi = isXiaomiDevice();
        String rawVi = sys.readSecure(KEY_VOICE_INTERACTION);
        String rawVr = sys.readSecure(KEY_VOICE_RECOGNITION);
        String rawAs = sys.readSecure(KEY_ASSISTANT);
        String rawPowerKey = isXiaomi ? sys.readSystem(KEY_SYS_LONG_PRESS_POWER) : null;
        String rawPowerXiaoAi = isXiaomi ? sys.readSystem(KEY_SYS_LONG_PRESS_XIAOAI) : null;

        ComponentName viCn = SystemSettingsHelper.parseComponent(rawVi);
        ComponentName vrCn = SystemSettingsHelper.parseComponent(rawVr);
        ComponentName asCn = SystemSettingsHelper.parseComponent(rawAs);

        boolean thirdPartyVi = viCn != null && !XIAOAI_PKG.equals(viCn.getPackageName());
        boolean xiaomiRec = vrCn != null && XIAOAI_SPEECH_PKG.equals(vrCn.getPackageName());
        boolean oneKeyCleanRisk = isXiaomi && thirdPartyVi && xiaomiRec;

        boolean powerKeyHijacked = isXiaomi && thirdPartyVi && (
                (rawPowerKey != null && !"launch_google_search".equals(rawPowerKey))
                        || "1".equals(rawPowerXiaoAi)
        );

        return new AssistantSnapshot(
                sys.hasWriteSecurePermission(),
                isXiaomi,
                viCn,
                vrCn,
                asCn,
                rawVi,
                rawVr,
                rawAs,
                rawPowerKey,
                rawPowerXiaoAi,
                oneKeyCleanRisk,
                powerKeyHijacked
        );
    }

    public Result selectAssistant(
            AssistantItem chosen,
            List<AssistantItem> recognitionServices,
            Strings s) {

        if (chosen == null) {
            Result r1 = writeSecure(KEY_VOICE_INTERACTION, "", s);
            if (!r1.ok) return r1;
            Result r2 = writeSecure(KEY_ASSISTANT, "", s);
            if (!r2.ok) return r2;
            return new Result(true, s.toastAssistantCleared());
        }

        String viStr = chosen.component.flattenToString();
        Result r1 = writeSecure(KEY_VOICE_INTERACTION, viStr, s);
        if (!r1.ok) return r1;
        Result r2 = writeSecure(KEY_ASSISTANT, viStr, s);
        if (!r2.ok) return r2;

        ComponentName pairedRec = resolveBestRecognition(chosen, recognitionServices);
        if (pairedRec != null) {
            Result r3 = writeSecure(KEY_VOICE_RECOGNITION, pairedRec.flattenToString(), s);
            if (!r3.ok) return r3;
            return new Result(true, s.toastAssistantSetPaired(chosen.label, pairedRec.flattenToShortString()));
        }
        return new Result(true, s.toastAssistantSet(chosen.label));
    }

    public Result fixAntiWipeRecognition(
            AssistantSnapshot snap,
            List<AssistantItem> assistants,
            List<AssistantItem> recognitionServices,
            Strings s) {

        if (snap.voiceInteractionCn == null) {
            return new Result(false, s.toastNoAssistantSelected());
        }
        AssistantItem active = null;
        for (AssistantItem it : assistants) {
            if (snap.voiceInteractionCn.equals(it.component)) {
                active = it;
                break;
            }
        }
        ComponentName target = active != null
                ? resolveBestRecognition(active, recognitionServices)
                : findRecognitionByPackage(snap.voiceInteractionCn.getPackageName(), recognitionServices);

        if (target == null) {
            return new Result(false, s.toastNoPairedRecognition(snap.voiceInteractionCn.getPackageName()));
        }
        Result r = writeSecure(KEY_VOICE_RECOGNITION, target.flattenToString(), s);
        if (!r.ok) return r;
        return new Result(true, s.toastAntiWipeFixed(target.flattenToShortString()));
    }

    public Result selectRecognition(AssistantItem chosen, Strings s) {
        String val = chosen != null ? chosen.component.flattenToString() : "";
        Result r = writeSecure(KEY_VOICE_RECOGNITION, val, s);
        if (!r.ok) return r;
        return new Result(true, chosen == null ? s.toastRecognitionCleared() : s.toastRecognitionSet(chosen.label));
    }

    public static String buildPowerKeyRepairCommand(String assistantPkg, boolean isXiaomi) {
        if (isXiaomi) {
            String base = "settings put system " + KEY_SYS_LONG_PRESS_POWER + " launch_google_search"
                    + " && settings put system " + KEY_SYS_LONG_PRESS_XIAOAI + " 0";
            if (assistantPkg != null && !assistantPkg.isEmpty()) {
                return base + " && cmd role add-role-holder android.app.role.ASSISTANT " + assistantPkg;
            }
            return base;
        }
        if (assistantPkg != null && !assistantPkg.isEmpty()) {
            return "cmd role add-role-holder android.app.role.ASSISTANT " + assistantPkg;
        }
        return "cmd role get-role-holders android.app.role.ASSISTANT";
    }

    private ComponentName resolveBestRecognition(AssistantItem chosen, List<AssistantItem> recs) {
        if (XIAOAI_PKG.equals(chosen.packageName)) {
            ComponentName xiaoAiRec = SystemSettingsHelper.parseComponent(XIAOAI_RECOGNITION);
            if (sys.isServiceValid(xiaoAiRec)) return xiaoAiRec;
        }
        if (chosen.declaredRecognition != null && sys.isServiceValid(chosen.declaredRecognition)) {
            return chosen.declaredRecognition;
        }
        return findRecognitionByPackage(chosen.packageName, recs);
    }

    private ComponentName findRecognitionByPackage(String pkg, List<AssistantItem> recs) {
        for (AssistantItem rec : recs) {
            if (pkg.equals(rec.packageName)) {
                return rec.component;
            }
        }
        return null;
    }

    private List<AssistantItem> queryServices(String action, boolean parseMeta) {
        PackageManager pm = ctx.getPackageManager();
        Intent query = new Intent(action);
        int flags = PackageManager.MATCH_ALL | PackageManager.GET_META_DATA;
        List<ResolveInfo> resolved = pm.queryIntentServices(query, flags);
        if (resolved == null) resolved = Collections.emptyList();

        Map<ComponentName, AssistantItem> dedup = new LinkedHashMap<>();
        for (ResolveInfo ri : resolved) {
            if (ri.serviceInfo == null) continue;
            ComponentName cn = new ComponentName(ri.serviceInfo.packageName, ri.serviceInfo.name);
            if (dedup.containsKey(cn)) continue;

            CharSequence cs = ri.loadLabel(pm);
            String label = cs != null ? cs.toString().trim() : "";
            if (label.isEmpty()) {
                try {
                    label = pm.getApplicationLabel(ri.serviceInfo.applicationInfo).toString();
                } catch (Exception ignored) {
                    label = ri.serviceInfo.packageName;
                }
            }
            Drawable icon = null;
            try {
                icon = ri.loadIcon(pm);
            } catch (Exception ignored) {
            }
            ComponentName declaredRec = parseMeta ? readDeclaredRecognition(pm, ri.serviceInfo) : null;
            dedup.put(cn, new AssistantItem(cn, ri.serviceInfo.packageName, label, icon, declaredRec));
        }

        List<AssistantItem> items = new ArrayList<>(dedup.values());
        items.sort(Comparator.comparing(o -> o.label.toLowerCase(Locale.ROOT)));
        return items;
    }

    private ComponentName readDeclaredRecognition(PackageManager pm, ServiceInfo si) {
        if (si.metaData == null || !si.metaData.containsKey(META_VOICE_INTERACTION)) {
            return null;
        }
        try (XmlResourceParser parser = si.loadXmlMetaData(pm, META_VOICE_INTERACTION)) {
            if (parser == null) return null;
            int event = parser.getEventType();
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && "voice-interaction-service".equals(parser.getName())) {
                    String rec = parser.getAttributeValue(ANDROID_NS, "recognitionService");
                    if (rec != null && !rec.trim().isEmpty()) {
                        String trimmed = rec.trim();
                        if (trimmed.contains("/")) {
                            return ComponentName.unflattenFromString(trimmed);
                        }
                        String cls = trimmed.startsWith(".") ? (si.packageName + trimmed) : trimmed;
                        return new ComponentName(si.packageName, cls);
                    }
                }
                event = parser.next();
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private Result writeSecure(String key, String value, Strings s) {
        SystemSettingsHelper.WriteStatus st = sys.writeSecure(key, value);
        if (st.ok) return new Result(true, "");
        if (st.missingPerm) return new Result(false, s.toastMissingPerm());
        if (st.securityError) return new Result(false, s.toastWriteDenied(st.detail));
        return new Result(false, s.toastWriteFailed(st.detail));
    }
}

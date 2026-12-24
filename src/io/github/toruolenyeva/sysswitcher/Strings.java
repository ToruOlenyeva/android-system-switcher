package io.github.toruolenyeva.sysswitcher;

import android.content.Context;

import io.github.toruolenyeva.sysswitcher.core.module.ModuleRegistry;
import io.github.toruolenyeva.sysswitcher.core.settings.AppPrefs;

import java.util.Locale;

/**
 * Bilingual (Chinese / English) string dictionary (geometric symbols only, zero emoji).
 */
public final class Strings {

    private final boolean zh;

    private Strings(boolean zh) {
        this.zh = zh;
    }

    public static Strings load(Context ctx) {
        String saved = new AppPrefs(ctx).getLangMode();
        boolean useZh;
        if (AppPrefs.LANG_ZH.equals(saved)) {
            useZh = true;
        } else if (AppPrefs.LANG_EN.equals(saved)) {
            useZh = false;
        } else {
            useZh = Locale.getDefault().getLanguage().startsWith("zh");
        }
        return new Strings(useZh);
    }

    public static Strings setLangMode(Context ctx, String mode) {
        new AppPrefs(ctx).setLangMode(mode);
        return load(ctx);
    }

    public String helpBtnLabel() { return zh ? "帮助" : "Help"; }
    public String settingsBtnLabel() { return zh ? "设置" : "Settings"; }
    public String modulesDialogTitle() { return zh ? "内置模块" : "Modules"; }
    public String modulesDialogDone() { return zh ? "完成" : "Done"; }
    public String modulesKeepOneToast() { return zh ? "至少保留一个模块" : "Keep at least one module"; }
    public String cancelBtn() { return zh ? "取消" : "Cancel"; }
    public String copyShortBtn() { return zh ? "复制" : "Copy"; }
    public String clearShortBtn() { return zh ? "清空" : "Clear"; }
    public String noneTitle() { return zh ? "无" : "None"; }
    public String advancedHelpTitle() { return zh ? "底层配置" : "Raw State"; }
    public String helpFaqTitle() { return zh ? "帮助与常见问题" : "Help & FAQ"; }
    public String openBrowserBtn() { return zh ? "浏览器打开" : "Open Browser"; }

    public String moduleLabel(String id) {
        if (ModuleRegistry.MOD_PASSKEY.equals(id)) return zh ? "通行密钥" : "Passkey";
        if (ModuleRegistry.MOD_ASSISTANT.equals(id)) return zh ? "数字助理" : "Assistant";
        return zh ? "无线 ADB" : "Wireless ADB";
    }

    public String appTitle() { return zh ? "系统切换台" : "System Switcher"; }
    public String appSubtitleDetailed() {
        return zh
                ? "免 Root 模块化系统工具 · 左右滑动切换模块"
                : "No-root modular switcher · Swipe left/right between modules";
    }
    public String permGrantedPill() { return zh ? "● 已授权" : "● Granted"; }
    public String permGrantedDetailedPill() {
        return zh ? "● 已授予 WRITE_SECURE_SETTINGS · 重启永久保留" : "● WRITE_SECURE_SETTINGS granted · Reboot persistent";
    }
    public String permMissingPill() { return zh ? "● 未授权 · 点此授权" : "● Not granted · Tap to grant"; }

    public String copyPcCmdBtn() { return zh ? "复制 PC 命令" : "Copy PC Cmd"; }
    public String adbCmdCopiedToast() { return zh ? "已复制命令" : "Command copied"; }
    public String configCopiedToast() { return zh ? "已复制" : "Copied"; }

    // --- Passkey ---
    public String ghostTitle() { return zh ? "▲ 检测到失效服务指针" : "▲ Broken Service Pointers"; }
    public String cleanGhostBtn() { return zh ? "清理失效指针" : "Clean Pointers"; }
    public String ghostCleanedToast() { return zh ? "已清理" : "Cleaned"; }
    public String primarySectionTitle() { return zh ? "首选服务" : "Preferred"; }
    public String primaryDetailedDesc() {
        return zh ? "控制 credential_service_primary 与默认自动填充框联动。" : "Sets credential_service_primary alongside default autofill.";
    }
    public String primaryNoneSub() { return zh ? "关闭首选通行密钥服务" : "Disable preferred provider"; }
    public String additionalSectionTitle() { return zh ? "其他服务" : "Additional"; }
    public String additionalDetailedDesc() {
        return zh ? "多选开启可恢复被国产系统隐藏的「其他服务」通行密钥开关。" : "Multi-select restores hidden Additional credential provider toggles.";
    }
    public String noCredServices() { return zh ? "未找到 CredentialProviderService" : "No providers found"; }
    public String primaryBadge() { return zh ? "首选" : "Primary"; }
    public String autofillFoldTitle() { return zh ? "自动填充微调" : "Autofill Override"; }
    public String autofillNoneSub() { return zh ? "仅关闭密码框填充" : "Disable autofill only"; }
    public String reapplyBtn() { return zh ? "重刷配置" : "Re-Apply"; }
    public String systemPickerBtn() { return zh ? "系统设置" : "System Settings"; }
    public String pickerFailedToast(String err) { return (zh ? "无法跳转：" : "Unavailable: ") + err; }
    public String labelLiveRead() { return zh ? "直读" : "Live"; }
    public String labelMirrored() { return zh ? "镜像" : "Mirror"; }
    public String copyConfigBtn() { return zh ? "复制快照" : "Copy State"; }
    public String switchContentDesc(String label) { return (zh ? "切换 " : "Toggle ") + label; }

    public String toastPrimaryCleared() { return zh ? "已关闭首选服务" : "Preferred cleared"; }
    public String toastPrimarySet(String label) { return (zh ? "首选已设为 " : "Preferred: ") + label; }
    public String toastAutofillCleared() { return zh ? "已关闭自动填充" : "Autofill disabled"; }
    public String toastAutofillSet(String label) { return (zh ? "自动填充：" : "Autofill: ") + label; }
    public String toastToggledOffPrimary(String label) { return zh ? ("已关闭 " + label + "（取消首选）") : ("Disabled " + label + " (primary cleared)"); }
    public String toastToggled(String label, boolean on) { return (zh ? (on ? "已开启 " : "已关闭 ") : (on ? "Enabled " : "Disabled ")) + label; }
    public String toastReappliedAll() { return zh ? "已重刷 3 项配置" : "Re-applied all 3 keys"; }
    public String toastMissingPerm() { return zh ? "请先在「无线 ADB」授权" : "Grant in Wireless ADB tab first"; }
    public String toastWriteDenied(String msg) { return (zh ? "写入被拒绝：" : "Denied: ") + msg; }
    public String toastWriteFailed(String msg) { return (zh ? "写入失败：" : "Failed: ") + msg; }

    // --- Assistant ---
    public String assistantAntiWipeOk() { return zh ? "● 防清理已联动" : "● Anti-wipe paired"; }
    public String powerKeyOkPill() { return zh ? "● 电源键映射正常" : "● Power key OK"; }
    public String assistantGenericOk() { return zh ? "● 识别服务已同步" : "● Recognition synced"; }
    public String antiWipeWarnTitle() { return zh ? "▲ 存在一键清理误杀风险" : "▲ OneKeyClean Wipe Risk"; }
    public String antiWipeFixBtn() { return zh ? "修复防误杀绑定" : "Fix Pairing"; }
    public String powerKeyHijackedTitle() { return zh ? "▲ 长按电源键仍被小爱接管" : "▲ Power Key Hijacked"; }
    public String powerKeyRepairBtn() { return zh ? "无线 ADB 修复" : "Repair via ADB"; }
    public String assistantSectionTitle() { return zh ? "数字助理" : "Digital Assistant"; }
    public String assistantDetailedDesc(boolean isXiaomi) {
        return isXiaomi
                ? (zh ? "切换助理自动联动同包名语音识别服务，防 HyperOS 一键清理清空助理（不影响小米 TTS）。"
                      : "Auto-pairs matching recognition service to prevent HyperOS OneKeyClean wipes (Xiaomi TTS unaffected).")
                : (zh ? "写入 voice_interaction_service 与 assistant，重启永久保留。"
                      : "Sets voice_interaction_service and assistant persistently across reboots.");
    }
    public String assistantNoneSub() { return zh ? "清空默认助理" : "Clear default assistant"; }
    public String recognitionFoldTitle() { return zh ? "语音识别微调" : "Recognition Override"; }
    public String recognitionNoneSub() { return zh ? "清空默认识别服务" : "Clear recognition service"; }

    public String toastAssistantCleared() { return zh ? "已清空数字助理" : "Assistant cleared"; }
    public String toastAssistantSet(String label) { return (zh ? "数字助理：" : "Assistant: ") + label; }
    public String toastAssistantSetPaired(String label, String rec) { return (zh ? ("已设为 " + label + " + ") : (label + " + ")) + rec; }
    public String toastNoAssistantSelected() { return zh ? "未选择数字助理" : "No assistant selected"; }
    public String toastNoPairedRecognition(String pkg) { return zh ? ("未找到 " + pkg + " 识别服务") : ("No RecognitionService in " + pkg); }
    public String toastAntiWipeFixed(String rec) { return (zh ? "已绑定 " : "Bound ") + rec; }
    public String toastRecognitionCleared() { return zh ? "已清空识别服务" : "Recognition cleared"; }
    public String toastRecognitionSet(String label) { return (zh ? "识别服务：" : "Recognition: ") + label; }

    // --- Wireless ADB ---
    public String adbCardTitle() { return zh ? "配对与连接" : "Pairing"; }
    public String adbPairingDetailedGuide() {
        return zh
                ? "1. 点「配对通知」发送通知\n2. 点「打开无线调试」开启开关并进入「输入配对码配对设备」\n3. 下拉通知栏点右侧 ⌄ 展开，点「输入配对码」填入 6 位码（勿切走配对弹窗）"
                : "1. Tap Pair Notif\n2. Tap Wireless Debug -> open Pair device with pairing code\n3. Pull shade, tap ⌄ to expand, tap Enter code (keep pairing dialog open)";
    }
    public String adbConnectedBadge(int port) { return (zh ? "● 已连接 :" : "● Ready :") + port; }
    public String adbPairingBadge(int port) { return (zh ? "● 配对 :" : "● Pair :") + port; }
    public String adbOfflineBadge() { return zh ? "○ 未开启" : "○ Off"; }
    public String adbOpenWirelessBtn() { return zh ? "打开无线调试" : "Wireless Debug"; }
    public String adbNotifBtn() { return zh ? "配对通知" : "Pair Notif"; }
    public String adbNotifSentToast() { return zh ? "已发通知：下拉点右侧 ⌄ 展开填码" : "Posted: pull shade & tap ⌄ to reply"; }
    public String adbPortShortHint(int detected) { return detected > 0 ? String.valueOf(detected) : (zh ? "端口" : "Port"); }
    public String adbCodeHint() { return zh ? "6 位码" : "6-digit"; }
    public String adbPairShortBtn() { return zh ? "配对" : "Pair"; }
    public String adbWorkingBtn() { return zh ? "执行中" : "Working"; }
    public String adbShellTitle() { return zh ? "命令台" : "Shell"; }
    public String adbShellDetailedDesc() {
        return zh ? "通过本机 127.0.0.1 mTLS 1.3 回环通道执行快捷或任意 Shell 命令。" : "Executes quick or custom commands over local 127.0.0.1 mTLS 1.3 ADB.";
    }
    public String adbQuickGrantBtn() { return zh ? "自授权限" : "Self-Grant"; }
    public String adbQuickPowerBtn() { return zh ? "修电源键" : "Power Key"; }
    public String adbRepairPowerBtn() { return zh ? "修复电源键" : "Repair Power Key"; }
    public String adbSyncRoleBtn() { return zh ? "同步助理" : "Sync Role"; }
    public String adbCustomCmdHint() { return zh ? "输入任意 shell 命令" : "Enter shell command"; }
    public String adbRunBtn() { return zh ? "执行" : "Run"; }
    public String adbNeedCmdToast() { return zh ? "请输入命令" : "Enter a command"; }
    public String adbNeedCodeToast() { return zh ? "请输入配对码" : "Enter pairing code"; }
    public String adbInvalidPortToast() { return zh ? "端口无效" : "Invalid port"; }
    public String adbAdvancedTitle() { return zh ? "高级与离线命令" : "Advanced & PC Fallback"; }
    public String adbConnectPortHint(int detected) { return detected > 0 ? (zh ? ("连接端口 (" + detected + ")") : ("Connect (" + detected + ")")) : (zh ? "手动指定连接端口" : "Manual connect port"); }
    public String adbSavePortBtn() { return zh ? "保存连接端口" : "Save Port"; }
    public String adbPortSavedToast(String p) { return (zh ? "已锁定端口 " : "Locked port ") + p; }
    public String adbPortClearedToast() { return zh ? "已恢复自动探测" : "Auto-detect restored"; }
    public String adbSelfGrantDone() { return zh ? "自授权限完成" : "Grant done"; }
    public String adbRepairPowerDone() { return zh ? "电源键修复完成" : "Power key fixed"; }
    public String adbSyncRoleDone() { return zh ? "助理角色已同步" : "Role synced"; }
    public String adbTestShellDone() { return zh ? "Shell 正常" : "Shell OK"; }
    public String adbErrNoPairingPort() { return zh ? "请先打开系统配对码弹窗或填写端口" : "Open pairing dialog or enter port"; }
    public String adbErrNoConnectPort() { return zh ? "请先开启无线调试或填写连接端口" : "Enable Wireless Debugging or enter port"; }
    public String adbPairAndGrantOk(int p, int c, String out) { return (zh ? "配对并授权完成 :" : "Paired & granted :") + p + "->" + c + (out.isEmpty() ? "" : ("\n" + out)); }
    public String adbPairOnlyOk(int p) { return zh ? ("配对成功 :" + p + "，返回点「自授权限」") : ("Paired :" + p + "; tap Self-Grant"); }
    public String adbActionFailed(String err) { return (zh ? "失败：" : "Error: ") + err; }

    // --- Clean Pairing Notification (BigTextStyle, no circular avatar) ---
    public String notifChannelName() { return zh ? "无线 ADB 配对" : "ADB Pairing"; }
    public String notifPairingTitle() { return zh ? "配对码输入" : "ADB Pairing Code"; }
    public String notifPairingBody() { return zh ? "点右侧 ⌄ 展开后点「输入配对码」（勿切走配对弹窗）" : "Tap ⌄ to expand, then tap Enter code (keep pairing dialog open)"; }
    public String notifPairingBodyWithPort(String port) { return zh ? ("已探测端口 " + port + "，点右侧 ⌄ 展开填 6 位码") : ("Port " + port + " ready; tap ⌄ to expand & enter code"); }
    public String notifInputHint() { return zh ? "6 位码" : "6-digit"; }
    public String notifActionSubmit() { return zh ? "输入配对码" : "Enter code"; }
    public String notifWorking() { return zh ? "执行中..." : "Working..."; }

    // --- Settings & About & Updater ---
    public String settingsTitle() { return zh ? "设置" : "Settings"; }
    public String settingsSectionDisplay() { return zh ? "显示与交互" : "Display & Motion"; }
    public String settingsSectionApp() { return zh ? "应用与支持" : "App & Support"; }
    public String settingsUiModeTitle() { return zh ? "界面密度" : "Layout Mode"; }
    public String settingsUiModeSub() { return zh ? "切换简洁卡片与带说明的详细布局" : "Switch between minimal cards and guided descriptions"; }
    public String modeCompactLabel() { return zh ? "简洁模式" : "Compact"; }
    public String modeDetailedLabel() { return zh ? "详细模式" : "Detailed"; }
    public String settingsAnimTitle() { return zh ? "界面动效" : "Animations"; }
    public String settingsAnimSub() { return zh ? "滑页、滑块、展开折叠与按压微反馈" : "Swipe pager, tab slider, fold & press transitions"; }
    public String settingsLangTitle() { return zh ? "界面语言" : "Language"; }
    public String langAutoLabel() { return zh ? "跟随系统" : "System"; }
    public String settingsSectionHelp() { return zh ? "帮助与支持" : "Help & Support"; }
    public String settingsHelpSub() { return zh ? "通行密钥、数字助理、无线 ADB 完整排查" : "Full guides for Passkey, Assistant & Wireless ADB"; }
    public String settingsHomepageTitle() { return zh ? "项目主页" : "Project Homepage"; }
    public String settingsSectionAbout() { return zh ? "更新与关于" : "Updates & About"; }
    public String updateCheckTitle() { return zh ? "检查更新" : "Check for Updates"; }
    public String updateCurrentVerSub(String ver) { return zh ? ("当前版本 v" + ver + " · 仅手动联网检查 GitHub Releases") : ("v" + ver + " · Manual-only GitHub Releases check"); }
    public String updateCheckingText() { return zh ? "正在检查 GitHub Releases..." : "Checking GitHub Releases..."; }
    public String updateAvailableBadge(String tag) { return zh ? ("发现新版本 " + tag + " · 点击查看") : ("Update " + tag + " available · Tap"); }
    public String updateAvailableTitle(String tag) { return zh ? ("发现新版本 " + tag) : ("Update Available: " + tag); }
    public String updateUpToDateText(String ver) { return zh ? ("已是最新版本 (v" + ver + ")") : ("Up to date (v" + ver + ")"); }
    public String updateNoReleaseText() { return zh ? "仓库暂无已发布 Release" : "No published releases yet"; }
    public String updateNoReleaseDialogBody() {
        return zh ? "当前 GitHub 仓库尚无正式 Release 安装包，可在浏览器查看源码或自行构建。" : "No published release APK exists yet. Open Releases in browser to check source builds.";
    }
    public String updateNoNotesText() { return zh ? "无附加更新说明。" : "No release notes provided."; }
    public String updateCheckFailedText(String err) { return (zh ? "检查失败：" : "Check failed: ") + err; }
    public String updateDownloadBtn() { return zh ? "下载并安装" : "Download & Install"; }
    public String updateDownloadingToast() { return zh ? "已交给系统下载管理器下载..." : "Downloading via system DownloadManager..."; }
    public String updateDownloadFailedToast() { return zh ? "下载或拉起安装失败，请尝试浏览器打开" : "Download or install failed; try browser"; }
    public String updateInstallPermHint() { return zh ? "请先允许「安装未知应用」后重试" : "Allow 'Install unknown apps' and retry"; }
    public String aboutTitle() { return zh ? "关于系统切换台" : "About System Switcher"; }
    public String aboutSummaryShort() {
        return zh
                ? "零第三方依赖纯原生工具。默认仅本机回环通信，仅在点击「检查更新」时访问 GitHub Releases；MIT 协议开源。"
                : "Zero-dependency native utility. Loopback-only by default; contacts GitHub Releases only on manual update checks. MIT licensed.";
    }
    public String aboutDialogBody(String ver, String pkg) {
        if (zh) {
            return "系统切换台（Android System Switcher）\n版本：v" + ver
                    + "\n包名：" + pkg
                    + "\n协议：MIT License"
                    + "\n\n技术特征：\n• 零 Gradle / 零第三方 JAR / 零 NDK\n• 内置纯 Java Ed25519 SPAKE2 + mTLS 1.3 无线 ADB\n• 仅手动点击「检查更新」时请求 GitHub API，无后台遥测\n\n贡献者：Toru Olenyeva · Google Antigravity";
        }
        return "Android System Switcher\nVersion: v" + ver
                + "\nPackage: " + pkg
                + "\nLicense: MIT License"
                + "\n\nHighlights:\n• Zero Gradle / Zero external JARs / Zero NDK\n• Built-in pure-Java Ed25519 SPAKE2 + mTLS 1.3 ADB\n• Zero background telemetry; GitHub checked manually only\n\nCredits: Toru Olenyeva · Google Antigravity";
    }

    // --- Full FAQ ---
    public String faqSectionTitle(String moduleId) {
        if (ModuleRegistry.MOD_PASSKEY.equals(moduleId)) return zh ? "通行密钥与自动填充 FAQ" : "Passkey & Autofill FAQ";
        if (ModuleRegistry.MOD_ASSISTANT.equals(moduleId)) return zh ? "数字助理与电源键 FAQ" : "Assistant & Power Key FAQ";
        return zh ? "无线 ADB 与跨品牌 FAQ" : "Wireless ADB & Cross-Brand FAQ";
    }

    public String[] faqItems(String moduleId) {
        if (ModuleRegistry.MOD_PASSKEY.equals(moduleId)) {
            return zh ? new String[]{
                    "为什么简洁模式下看不到包名？",
                    "简洁模式仅保留图标与应用名以保持清爽（同名服务会自动附短区分名）；在设置页切换「详细模式」后，各模块会统一显示简洁应用包名，完整组件路径可在「底层配置」快照中查看与复制。",
                    "Android 15+ 为何提示「镜像」而不是「直读」？",
                    "Android 15–17 限制非特权应用读取 credential_service 列表，但持 WRITE_SECURE_SETTINGS 仍可实时写入。应用会通过本地镜像与可读的 autofill_service 自动对齐，无需手动干预。",
                    "锁定密码库时为何偶尔回退到 Google？",
                    "部分定制系统（如 HyperOS）会过滤锁定态的第三方凭证卡片，保持密码管理器自启动、无限制省电并在使用前解锁即可。",
                    "授完权后需要一直开着开发者选项吗？",
                    "不需要。通行密钥切换全部走标准 WRITE_SECURE_SETTINGS，授权一次即可关闭无线调试与开发者选项，重启后永久保留。若 OTA 重置，点「重刷配置」即可恢复。"
            } : new String[]{
                    "Why are package names hidden in Compact mode?",
                    "Compact mode shows icon and app name only (disambiguating duplicate labels automatically). Switch to Detailed mode in Settings to show unified package names across modules; full paths remain inside Raw State.",
                    "Why does Android 15+ show Mirror instead of Live?",
                    "Android 15–17 blocks reading credential_service lists for non-system apps, while writes still apply immediately via WRITE_SECURE_SETTINGS.",
                    "Why does HyperOS fall back to Google when locked?",
                    "Some ROMs filter locked third-party credential cards. Allow autostart, disable battery restrictions, and keep your vault unlocked.",
                    "Must Developer Options stay enabled?",
                    "No. Switching uses WRITE_SECURE_SETTINGS and persists across reboots with Developer Options off. Use Re-Apply if an OTA resets defaults."
            };
        }
        if (ModuleRegistry.MOD_ASSISTANT.equals(moduleId)) {
            return zh ? new String[]{
                    "为什么切了第三方助理后一键清理会被清空？",
                    "HyperOS 一键清理强杀 com.xiaomi.mibrain.speech 时会联动清空默认助理。本工具切换时会自动绑定同包名的 voice_recognition_service，从根源避免被误杀。",
                    "会影响小爱语音合成（TTS 朗读）吗？",
                    "不会。TTS 引擎由独立系统键 tts_default_synth 控制，切换数字助理或识别服务均不会影响小米 TTS。",
                    "长按电源键仍然呼出小爱怎么办？",
                    "小米私有键 long_press_power_key 与 long_press_power_launch_xiaoai 受系统保护，无法由普通权限写入。临时开启无线调试后点「修复电源键」即可一键恢复；非小米机型自动隐藏此项。"
            } : new String[]{
                    "Why does HyperOS OneKeyClean wipe 3rd-party assistants?",
                    "Force-stopping com.xiaomi.mibrain.speech clears the interactor if mixed with a 3rd-party assistant. System Switcher auto-pairs matching voice_recognition_service metadata to prevent this.",
                    "Does this break Xiaomi TTS?",
                    "No. TTS uses the separate tts_default_synth key and remains untouched.",
                    "What if long-pressing Power still triggers XiaoAi?",
                    "Xiaomi protects long_press_power_key and long_press_power_launch_xiaoai. Enable Wireless Debugging briefly and tap Repair Power Key. Hidden automatically on non-Xiaomi devices."
            };
        }
        return zh ? new String[]{
                "不同品牌手机需要打开哪些开关？",
                "Pixel / 三星等原生接近系统仅需开启「无线调试」；小米 / Redmi / POCO 需同时开启「USB 调试（安全设置）」；OPPO / 一加 / 真我通常需开启「禁止权限监控」。",
                "为什么点击配对通知主体不会跳转新弹窗？",
                "真机实测 Android 17 上任何抢占焦点的 Activity（即使透明）都会触发系统配对弹窗关闭监听端口。因此通知不设跳转，下拉后展开点「输入配对码」即可无损填码。",
                "局域网 AP 隔离扫不到端口怎么办？",
                "可在「配对与连接」直接手填配对端口，并在「高级与离线命令」中手动锁定无线调试连接端口，绕过 mDNS 探测。",
                "会访问外网吗？",
                "日常功能与无线 ADB 仅连接本机 127.0.0.1 与局域网 mDNS，不上传任何数据；只有你在设置中手动点击「检查更新」时才会访问 GitHub Releases API。"
        } : new String[]{
                "Which switches are needed on each brand?",
                "Pixel/Samsung: Wireless Debugging only. Xiaomi/Redmi/POCO: also enable USB debugging (Security settings). OPPO/OnePlus/Realme: disable permission monitoring.",
                "Why does tapping the notification body not open a dialog?",
                "On Android 17, any Activity taking focus pauses WirelessDebuggingFragment and closes the pairing port. Reply directly from the expanded notification action instead.",
                "What if LAN AP isolation blocks mDNS?",
                "Enter the pairing port directly and lock the connect port inside Advanced & PC Fallback.",
                "Does the app access the internet?",
                "Daily features and Wireless ADB stay strictly on 127.0.0.1 loopback and LAN mDNS. GitHub Releases is contacted only when you manually tap Check for Updates."
        };
    }
}

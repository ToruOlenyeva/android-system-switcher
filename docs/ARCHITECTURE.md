[English](ARCHITECTURE.en.md) | [简体中文](ARCHITECTURE.md)

# Android System Switcher 架构设计文档 (v2.0.0)

本文档阐述系统切换台（原 Android Credential Switcher）v2.0.0 的模块化架构、`Settings.Secure` / `Settings.System` 权限边界、HyperOS 一键清理防误杀联动机制，以及纯 Java 零依赖无线 ADB（TLS 1.3 + Ed25519 SPAKE2）协议实现。

## 1. 模块化工程目录树

应用延续纯标准 Java + 原生 Android Framework 栈，零 Gradle、零第三方 JAR、零 NDK `.so`，自 v2.0.0 起正式启用新包名 `io.github.toruolenyeva.sysswitcher`：

```
android-credential-switcher/
├── AndroidManifest.xml                  # v2.0.0 权限契约、Intent Queries 与配对广播接收器
├── build.ps1 / build.sh                 # 零 Gradle 离线 CLI 构建流水线（aapt2 + javac + d8 + apksigner）
├── res/
│   ├── drawable/ & drawable-anydpi-v26/ # 扁平双开关自适应矢量图标（#1677FF）
│   └── values/ & values-zh/             # 系统应用名（System Switcher / 系统切换台）
└── src/io/github/toruolenyeva/sysswitcher/
    ├── MainActivity.java                # 固定顶栏（帮助/设置）、滑块标签、ModulePagerView 宿主
    ├── Strings.java                     # 运行时中英双语字典（含设置/详细模式/完整 FAQ/更新文案）
    ├── UiKit.java                       # 日夜色板、ValueAnimator 折叠动画、统一包名格式化与 launchSettingsNewTask
    ├── core/
    │   ├── settings/
    │   │   ├── SystemSettingsHelper.java  # Settings.Secure/System 读写与组件校验
    │   │   └── AppPrefs.java              # 动效开关、简洁/详细模式与三档语言持久化
    │   ├── module/ModuleRegistry.java     # 模块启用状态与当前标签页持久化
    │   ├── update/AppUpdater.java         # 手动触发 GitHub Releases 检查与 DownloadManager 安装
    │   └── adb/
    │       ├── AdbKeyPair.java            # RSA-2048 持久化、X.509v3 自签证书、524B 公钥与自定义 KeyManager
    │       ├── Spake25519.java            # 纯 Java BoringSSL 兼容 Ed25519 SPAKE2 状态机
    │       ├── AdbPairingClient.java      # TLS 1.3 配对、exportKeyingMaterial 与 AES-128-GCM PeerInfo
    │       ├── AdbTlsClient.java          # CNXN / STLS 升级与 OPEN / WRTE / CLSE Shell 执行
    │       ├── AdbMdnsDiscovery.java      # NsdManager 双路 mDNS 配对/连接端口发现
    │       └── AdbPairingReceiver.java    # 带应用图标的 MessagingStyle + RemoteInput 处理器
    ├── modules/
    │   ├── passkey/CredentialStore.java & PasskeyPanel.java     # 通行密钥与自动填充（统一包名 + 就地折叠）
    │   └── assistant/AssistantStore.java & AssistantPanel.java  # 数字助理、品牌判定与电源键模块
    └── ui/
        ├── ModulePagerView.java           # 零依赖水平跟手滑动分页容器（OverScroller + VelocityTracker）
        ├── HelpActivity.java              # 全屏纯色扁平帮助与常见问题页面
        ├── SettingsActivity.java          # 精简双卡设置页（密度、无闪烁动效/更新、语言、模块与关于弹窗）
        └── AdbPanel.java                  # 无线调试定位、配对通知、任意 Shell 命令台与折叠高级项
```

## 2. 通行密钥模块与 Android 15–17 限读镜像

使用 `SharedPreferences("sys_switcher_state")` 保存镜像与模块开关状态（`initialized`、`mirrored_primary`、`mirrored_creds`、`ui_lang`、`mod_enabled_<id>`、`active_tab`）：

- `credential_service_primary` / `credential_service`：Android 15+ 屏蔽非特权应用直读（返回 `null`），但持有 `WRITE_SECURE_SETTINGS` 仍可实时写入；`CredentialStore.loadSnapshot()` 采用「直读优先 -> 镜像回落 -> 首启 `autofill_service` 反查」三级解析策略。
- `detectGhostPointers()`：通过 `PackageManager.getServiceInfo()` 检测卸载残留失效组件并提供一键清理。

## 3. 数字助理模块与 HyperOS 防一键清理联动

在 HyperOS 4 上，系统 `OneKeyClean` 仅豁免了 `com.miui.voiceassist`；当第三方数字助理与小米默认语音识别服务（`com.xiaomi.mibrain.speech/.asr.AsrService`）混搭时，一键清理强杀小米语音识别进程会触发 `setCurInteractor(null)` 清空第三方助理。

- `AssistantStore.queryVoiceAssistants()` 读取 `<voice-interaction-service>` 元数据中的 `android:recognitionService` 属性。
- `selectAssistant()` 切换 `voice_interaction_service` 与 `assistant` 时，自动同步绑定同包名 `voice_recognition_service`（选回超级小爱时自动配对回 `com.xiaomi.mibrain.speech/.asr.AsrService`）。
- 检测到第三方助理仍混搭 `com.xiaomi.mibrain.speech` 时自动显示告警卡片并提供一键修复。
- `long_press_power_key` 与 `long_press_power_launch_xiaoai` 属于小米受保护的 `Settings.System` 私有键，无法由 `Settings.System.putString()` 直接写入。`AssistantStore.isXiaomiDevice()` 自动判定机型品牌：仅在小米系设备上显示防一键清理与电源键映射诊断，并执行私有键修复；非小米设备隐藏小米专属条目，仅保留通用 `cmd role add-role-holder android.app.role.ASSISTANT` 助理角色同步。

## 4. 内置纯 Java 无线 ADB 引擎协议对齐细节

完全对照 BoringSSL `spake25519.cc` 与 AOSP `pairing_auth.cpp` / `aes_128_gcm.cpp` / `pairing_connection.cpp` / `tls_connection.cpp` 实现，无任何 C/C++ 原生库：

| 协议环节 | 精确字节契约（已于真机 Android 17 `adbd` 实测通过） |
| :--- | :--- |
| <b>TLS 导出密钥</b> | Android 12+ 公开 API `SSLSockets.exportKeyingMaterial(socket, "adb-label\0", null, 64)`（label 含末尾 `\0` 共 10 字节；API 30 回退 Conscrypt 反射） |
| <b>SPAKE2 角色名</b> | `"adb pair client\0"` / `"adb pair server\0"`（均含 `\0` 共 16 字节） |
| <b>SPAKE2 私钥与口令</b> | `private_key = (rnd mod L) << 3`；`password_scalar = SHA-512(code \|\| ekm) mod L` 后按 BoringSSL 规则加 `L/2L/4L` 清除低 3 位；transcript 哈希中写入 <b>64 字节原始 `SHA-512(password)`</b> |
| <b>AES-128-GCM 密钥与 Nonce</b> | HKDF-SHA256 空 salt、`info = "adb pairing_auth aes-128-gcm key"`（32 字节无 `\0`），12 字节 nonce 前 8 字节为小端 `uint64_t seq` |
| <b>mTLS 1.3 客户端证书</b> | 自定义 `X509ExtendedKeyManager` 无条件返回本地自签 RSA-2048 证书（绕过 Conscrypt 默认 `KeyManager` 因 `adbd` `CertificateRequest` issuer 过滤丢弃证书导致 `PEER_DID_NOT_RETURN_A_CERTIFICATE`） |
| <b>AOSP 524B 公钥格式</b> | 64 字小端模数、`n0inv = -n[0]^-1 mod 2^32`、`rr = R^2 mod n`、公钥指数 `e`，Base64 后填入 8192 字节 `PeerInfo`（首字节 `0`） |

## 5. 通知防抢焦、独立窗口跳转与构建流水线

- <b>`MessagingStyle` 免长按配对通知（带应用图标去字母圆标）</b>：真机实测 HyperOS 4（Android 17）上：① 任何抢占焦点的 Activity（即使 `windowIsTranslucent=true`）都会暂停 `WirelessDebuggingFragment` 并关闭配对端口；② `BigTextStyle` 会被 HyperOS 隐藏右侧 `⌄` 展开按钮，仅 `MessagingStyle` 保留。因此 `AdbPairingReceiver` 保留 `Notification.MessagingStyle` + `CATEGORY_MESSAGE` + `SEMANTIC_ACTION_REPLY` + `RemoteInput` 且<b>不设置 `contentIntent`</b>，同时为 `Person` 显式传入 `Icon.createWithResource(ctx, R.drawable.ic_launcher)` 替换掉默认的粉色首字母圆标（`A`）。
- <b>独立任务窗口跳转与无线调试定位</b>：`UiKit.launchSettingsNewTask()` 设置 `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TOP`（分屏模式下附加 `FLAG_ACTIVITY_LAUNCH_ADJACENT`），保证系统设置与本应用位于两个独立 Task 中。「打开无线调试」先探测 `android.settings.WIRELESS_DEBUGGING_SETTINGS`，回退至 `ACTION_APPLICATION_DEVELOPMENT_SETTINGS` 并附带 `:settings:fragment_args_key="toggle_adb_wireless"`，在 HyperOS 4 上可自动滚动并高亮「无线调试」。
- <b>零 Gradle 构建</b>：`aapt2 compile/link` -> `javac --release 11` -> `d8 --min-api 29` -> `zipalign` -> `apksigner`（V2/V3 签名），产物约 `101 KB`。
- <b>权限边界</b>：`INTERNET` 与 `ACCESS_NETWORK_STATE` 默认仅用于 `127.0.0.1` 回环 `adbd` 与局域网 mDNS，仅在手动点击「检查更新」时请求 GitHub Releases API；`REQUEST_INSTALL_PACKAGES` 仅用于手动下载 APK 后拉起安装；`android:allowBackup="false"`；`AdbPairingReceiver` 与 `SettingsActivity` 均设置 `android:exported="false"`。

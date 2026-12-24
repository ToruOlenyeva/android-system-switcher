[English](README.en.md) | [简体中文](README.md)

<div align="center">
  <img src="assets/logo.svg" alt="Android System Switcher Logo" width="72" height="72" />
  <h1>Android System Switcher (v2.0.0)</h1>
  <p>
    <b>免 Root / 免 Shizuku 的 Android 14–17 与 HyperOS 模块化系统切换台</b><br>
    一次授权永久生效 · 内置「通行密钥」「数字助理与长按电源键」「纯 Java 无线 ADB 自助授权」三大可按需开关模块。
  </p>
  <p>
    <a href="https://developer.android.com/training/sign-in/passkeys"><img src="https://img.shields.io/badge/Android-14--17%20%7C%20HyperOS%203%2F4-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 14-17 & HyperOS 3/4" /></a>
    <a href="AndroidManifest.xml"><img src="https://img.shields.io/badge/Network-127.0.0.1%20Loopback%20Only-brightgreen?style=flat-square" alt="Loopback Only Network" /></a>
    <a href="docs/ARCHITECTURE.md"><img src="https://img.shields.io/badge/Dependencies-Zero-blue?style=flat-square" alt="Zero Dependencies" /></a>
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-orange?style=flat-square" alt="MIT License" /></a>
    <a href="https://github.com/ToruOlenyeva/android-system-switcher/stargazers"><img src="https://img.shields.io/github/stars/ToruOlenyeva/android-system-switcher?style=flat-square&logo=github" alt="GitHub Stars" /></a>
  </p>
</div>

> <b>原 Android Credential Switcher 已升级为模块化「系统切换台」</b>：自 v2.0.0 起正式启用契合多模块定位的新包名 `io.github.toruolenyeva.sysswitcher`（产物 `android-system-switcher-v2.0.0.apk`）；v1.0.0 旧版用户安装后可通过内置「无线 ADB」标签页免电脑完成一次自助授权，再卸载旧包 `credswitcher`。

---

## 核心特性

- <b>模块化按需开关</b>：右上角点击「模块」即可自由开启或隐藏任意内置模块（通行密钥 / 数字助理 / 无线 ADB），关闭即从顶部标签栏隐藏，日常仅保留常用功能。
- <b>模块 1 · 通行密钥与自动填充（Passkey）</b>：完整恢复被 HyperOS 3/4、ColorOS、OriginOS 隐藏的「其他服务」多选开关，支持 Preferred + Additional 双层联动、Android 15–17 限读镜像同步、幽灵指针一键清理与 OTA 重刷。
- <b>模块 2 · 数字助理与长按电源键（Assistant）</b>：动态扫描本机所有 `VoiceInteractionService` 与 `RecognitionService`（Conduit / 超级小爱 / Home Assistant / Google 等）；切换时<b>自动联动绑定同包名 `voice_recognition_service`</b>，根治 HyperOS 一键清理强杀小米语音服务导致清空第三方助理的问题。通过 `AssistantStore.isXiaomiDevice()` 自动区分品牌：小米机型检测 `long_press_power_key` / `long_press_power_launch_xiaoai` 并提供一键修复，非小米机型隐藏小米私有诊断并回退至通用 `cmd role` 同步助理角色。
- <b>模块 3 · 内置纯 Java 无线 ADB 引擎与命令台（Wireless ADB）</b>：无需电脑、无需 Shizuku、无需 NDK `.so` 或第三方加密库。纯 Java 实现 BoringSSL 兼容的 Ed25519 SPAKE2 配对、`SSLSockets.exportKeyingMaterial` 导出密钥、AES-128-GCM `PeerInfo` 交换与 mTLS 1.3 Shell 执行。支持 mDNS 自动探测端口、独立任务窗口直达并高亮「无线调试」、带应用图标的 `MessagingStyle` 免长按通知（无字母圆标，单击右侧 `⌄` 展开即填 6 位配对码且不切走配对弹窗）与<b>自定义任意 Shell 命令台</b>（含快捷按钮、可选择输出与「复制」「清空」）。
- <b>流畅滑页动效、简洁/详细模式与独立设置/帮助页</b>：内置零依赖水平滑页（`ModulePagerView`）与实时联动标签滑块，折叠卡片采用逐帧 `ValueAnimator` 高度裁切展开（无割裂灰框），动效可于「设置」页一键关闭。顶栏收敛为「帮助」「设置」双入口，「内置模块」收口在设置页；简洁模式隐藏包名仅留应用名，详细模式统一显示包名与引导文案。独立全屏「帮助与常见问题」页与主界面配色完全一致；设置页精简为双卡片，内含仅手动触发的 GitHub Releases 检查更新与自定义「关于」弹窗（含项目主页入口）。
- <b>精简扁平视觉与全新双开关图标</b>：零 Gradle、零 AndroidX / Compose 依赖，全量套件 APK 仅约 `101 KB`；采用扁平双开关矢量图标（`#1677FF`），默认简洁模式配合单枚授权胶囊，切换「详细模式」即可展示各区说明与步骤指引。

---

## 权限边界说明（透明披露）

- `WRITE_SECURE_SETTINGS`：由用户通过内置无线 ADB 或电脑 USB 一次性授予，用于读写通行密钥与数字助理等 `Settings.Secure` 键，重启及关闭开发者选项后永久保留。
- `INTERNET` / `ACCESS_NETWORK_STATE`：<b>默认仅用于内置无线 ADB 连接本机 `127.0.0.1` 回环 `adbd` 与局域网 mDNS 端口探测</b>；仅当用户在设置中手动点击「检查更新」时才会访问 GitHub Releases API，绝无后台联网或遥测。
- `REQUEST_INSTALL_PACKAGES`：仅用于用户在「检查更新」发现新版本并点击「下载并安装」后，拉起系统安装器更新本应用。
- `POST_NOTIFICATIONS`：仅用于在发起配对时发送一条带 `RemoteInput` 回复框的本地通知，方便在系统无线调试界面直接输入 6 位配对码。
- `QUERY_ALL_PACKAGES`：配合 `<queries>` 扫描本机已安装的密码管理器、数字助理与语音识别服务。

---

## 架构与工作流

```mermaid
flowchart TD
    A["MainActivity + ModuleRegistry<br>(按需开关内置模块)"] --> B["模块 1: 通行密钥与自动填充<br>(CredentialStore)"]
    A --> C["模块 2: 数字助理与电源键<br>(AssistantStore)"]
    A --> D["模块 3: 内置纯 Java 无线 ADB<br>(NsdManager + SPAKE2 + mTLS 1.3)"]
    B --> E["SystemSettingsHelper<br>(Settings.Secure / WRITE_SECURE_SETTINGS)"]
    C --> E
    C -- "私有 Settings.System 电源键修复" --> D
    D -- "pm grant / settings put system" --> F["本机 127.0.0.1 adbd"]
```

---

## 快速上手

### 1. 构建 APK（零 Gradle）

仅需安装 JDK 17+ 与 Android SDK（`android-34` 及以上平台 + Build-Tools）：

<b>Windows (PowerShell)</b>:
```powershell
.\build.ps1
```

<b>macOS / Linux</b>:
```bash
chmod +x build.sh && ./build.sh
```

产物位于 `dist/android-system-switcher-v2.0.0.apk`。

### 2. 免电脑一次性自助授权（内置无线 ADB）

1. 在「系统切换台」切换到「无线 ADB」标签页。
2. 点击「打开无线调试」-> 独立窗口打开系统开发者选项并自动滚动高亮「无线调试」，开启开关（小米设备需同步开启「USB 调试（安全设置）」；OPPO/一加需关闭权限监控；Pixel/三星仅需无线调试）。
3. 先点「配对通知」发送本地通知，再进入「无线调试」->「输入配对码配对设备」。下拉通知栏<b>单击右侧 `⌄` 展开</b>（无需长按，也不会抢占焦点关闭系统配对弹窗），点「输入配对码」填入 6 位配对码；也支持分屏模式下直接填入。
4. 确认顶部显示绿色「● 已授权」后，即可放心关闭无线调试与开发者选项。

### 3. 离线兜底：电脑 USB 授权

```bash
adb shell pm grant io.github.toruolenyeva.sysswitcher android.permission.WRITE_SECURE_SETTINGS
```

---

## 常见问题

- <b>从 v1.0.0 升级需要注意什么？</b>：因 v2.0.0 更换了包名 `io.github.toruolenyeva.sysswitcher`，需与旧包并存完成一次授权（推荐使用内置无线 ADB 免电脑自授），随后卸载旧包 `credswitcher`；系统 `autofill_service` 与数字助理配置会自动识别对齐。
- <b>切换数字助理会影响小爱 TTS 朗读吗？</b>：不会。TTS 引擎由独立键 `tts_default_synth` 控制，仍保持小米语音合成。
- <b>局域网存在 AP 隔离导致 mDNS 探测不到端口怎么办？</b>：「无线 ADB」页面同时提供手动配对端口与手动连接端口输入框，照着系统无线调试界面填入端口号即可正常配对与执行命令。
- <b>HyperOS 4 通行密钥锁库为何有时回退 Google？</b>：系统内置选择器裁剪了锁定态认证卡片，保持密码库解锁并授予自启动与无限制省电即可。

---

## 官方技术文档中心

| 模块名称 | 说明与技术细节 | 链接 |
| :--- | :--- | :--- |
| <b>系统架构设计</b> | 模块化分层、Ed25519 SPAKE2 / mTLS 1.3 协议实现、`Settings.Secure` 镜像与 HyperOS 防误杀分析 | [查看架构文档](docs/ARCHITECTURE.md) |
| <b>版本更新日志</b> | `v2.0.0` 与 `v1.0.0` 完整变更记录 | [查看更新日志](CHANGELOG.md) |
| <b>开源许可协议</b> | MIT 开源协议文本 | [查看协议](LICENSE) |

---

## 贡献与共创团队

- <b>[Toru Olenyeva](https://github.com/ToruOlenyeva)</b>
- <b>[Google Antigravity](https://antigravity.google/)</b>

---

## 开源协议

本项目基于 [<b>MIT License</b>](LICENSE) 开源。

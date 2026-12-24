[English](README.en.md) | [简体中文](README.md)

<div align="center">
  <img src="assets/logo.svg" alt="Android System Switcher Logo" width="72" height="72" />
  <h1>Android System Switcher (v2.0.0)</h1>
  <p>
    <b>免 Root / 免 Shizuku 的 Android 14–17 与 HyperOS 模块化系统切换台</b><br>
    一次授权永久生效 · 内置「通行密钥」「数字助理与长按电源键」「纯 Java 无线 ADB 自助授权与命令台」三大可按需开关模块。
  </p>
  <p>
    <a href="https://developer.android.com/training/sign-in/passkeys"><img src="https://img.shields.io/badge/Android-14--17%20%7C%20HyperOS%203%2F4-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 14-17 & HyperOS 3/4" /></a>
    <a href="AndroidManifest.xml"><img src="https://img.shields.io/badge/Network-Loopback%20%2B%20Manual%20Update-brightgreen?style=flat-square" alt="Loopback + Manual Update Only" /></a>
    <a href="docs/ARCHITECTURE.md"><img src="https://img.shields.io/badge/Dependencies-Zero-blue?style=flat-square" alt="Zero Dependencies" /></a>
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-orange?style=flat-square" alt="MIT License" /></a>
    <a href="https://github.com/ToruOlenyeva/android-system-switcher/stargazers"><img src="https://img.shields.io/github/stars/ToruOlenyeva/android-system-switcher?style=flat-square&logo=github" alt="GitHub Stars" /></a>
  </p>
</div>

> <b>原 Android Credential Switcher 已升级为模块化「系统切换台」</b>：自 v2.0.0 起正式启用契合多模块定位的新包名 `io.github.toruolenyeva.sysswitcher` 与新仓库名 `ToruOlenyeva/android-system-switcher`（产物 `android-system-switcher-v2.0.0.apk`）；v1.0.0 旧版用户安装后可通过内置「无线 ADB」标签页免电脑完成一次自助授权，再卸载旧包 `credswitcher`。

<div align="center">
  <img src="assets/preview-zh.png" width="880" alt="Android System Switcher 真机界面预览（通行密钥、数字助理、设置、帮助与常见问题）" />
</div>

---

## 核心特性

- <b>模块按需开关与流畅滑页</b>：内置零依赖水平滑页（`ModulePagerView`）与实时随手平移的标签滑块，支持模块间<b>左右滑动切换</b>；顶栏仅保留「帮助」「设置」双入口，「内置模块」开关收口在设置页中，可自由隐藏不常用的模块。
- <b>模块 1 · 通行密钥与自动填充（Passkey）</b>：完整恢复被小米 HyperOS 3/4、OPPO ColorOS、vivo OriginOS、荣耀 MagicOS 隐藏的「其他服务」多选开关，支持「首选 + 其他服务」双层联动、Android 15–17 限读镜像同步、失效指针一键清理与 OTA 重刷。
- <b>模块 2 · 数字助理与长按电源键（Assistant）</b>：动态扫描本机所有 `VoiceInteractionService` 与 `RecognitionService`（Conduit / Home Assistant / Google / 超级小爱等）；切换时<b>自动联动绑定同包名 `voice_recognition_service`</b>，根治 HyperOS 一键清理强杀小米语音服务导致清空第三方助理的问题。自动区分机型品牌：小米系展示防清理与电源键诊断并支持无线 ADB 一键修复，非小米系自动隐藏小米私有项并回退为通用 `cmd role` 同步。
- <b>模块 3 · 内置纯 Java 无线 ADB 引擎与命令台（Wireless ADB）</b>：无需电脑、无需 Shizuku、无需 NDK `.so` 或第三方加密库。纯 Java 实现 BoringSSL 兼容的 Ed25519 SPAKE2 配对、`SSLSockets.exportKeyingMaterial` 导出密钥、AES-128-GCM `PeerInfo` 交换与 mTLS 1.3 Shell 执行。支持 mDNS 自动探测端口、独立任务窗口跳转并高亮「无线调试」、带应用图标的免长按 `MessagingStyle` 配对通知与<b>任意 Shell 命令台</b>。
- <b>简洁/详细双密度、逐帧动效与精简双卡设置页</b>：折叠卡片采用逐帧 `ValueAnimator` 高度裁切展开（无割裂灰缝），全部动效可于设置页一键关闭；<b>简洁模式</b>隐藏包名仅留应用名，<b>详细模式</b>统一显示简洁包名与操作引导；内置独立全屏「帮助与常见问题」页、三档语言（跟随系统 / 中文 / EN）、自定义「关于」弹窗与<b>仅手动触发</b>的 GitHub Releases 检查更新。
- <b>极致轻量与零第三方依赖</b>：零 Gradle、零 AndroidX / Compose、零网络遥测，全量套件 APK 仅约 `101 KB`；采用扁平 `#1677FF` 双开关矢量图标，自动适配浅色与 AMOLED 暗色模式。

---

## 方案对比

| 维度 | Android System Switcher (v2.0.0) | Shizuku 类切换工具 | Root / LSPosed 模块 |
| :--- | :--- | :--- | :--- |
| <b>Root 权限</b> | 无需 | 无需 | 必需 |
| <b>Shizuku 常驻</b> | 无需 | 必需（每次重启需重开无线调试） | 无需 |
| <b>免电脑一次性自助授权</b> | 内置纯 Java 无线 ADB（无需额外 App） | 需依赖 Shizuku / LADB 跳板 | 不适用 |
| <b>关闭开发者选项</b> | 授完一次即可关闭 | 关闭无线调试后即失效 | 支持 |
| <b>Passkey 多选 + 助理防误杀 + 命令台</b> | 三合一按需开启 | 需安装多个分散工具 | 依赖特定 Hook 模块 |
| <b>锁库回退谷歌修复</b> | 提供原因排查（需解锁或配合 LSPosed） | 不支持 | 支持（如 Hook 替换选择器） |
| <b>联网边界与体积</b> | 默认仅回环，手动更新访问 GitHub（约 `101 KB`） | 通常含后台联网检查（数 MB） | 依赖 LSPosed 框架 |

---

## 权限边界说明（透明披露）

- `WRITE_SECURE_SETTINGS`：由用户通过内置无线 ADB 或电脑 USB 一次性授予，用于读写通行密钥与数字助理等 `Settings.Secure` 键，重启及关闭开发者选项后永久保留。
- `INTERNET` / `ACCESS_NETWORK_STATE`：<b>默认仅用于内置无线 ADB 连接本机 `127.0.0.1` 回环 `adbd` 与局域网 mDNS 端口探测</b>；仅当用户在设置中手动点击「检查更新」时才会访问 GitHub Releases API，绝无后台联网或遥测。
- `REQUEST_INSTALL_PACKAGES`：仅用于用户在「检查更新」发现新版本并点击「下载并安装」后，拉起系统安装器更新本应用。
- `POST_NOTIFICATIONS`：仅用于在发起配对时发送一条带 `RemoteInput` 回复框的本地通知，方便在不切走系统配对弹窗的前提下输入 6 位配对码。
- `QUERY_ALL_PACKAGES`：配合 `<queries>` 扫描本机已安装的密码管理器、数字助理与语音识别服务。

---

## 架构与工作流

```mermaid
flowchart TD
    A["MainActivity + ModulePagerView<br>(左右滑动 / 设置页按需开关模块)"] --> B["模块 1: 通行密钥与自动填充<br>(CredentialStore)"]
    A --> C["模块 2: 数字助理与电源键<br>(AssistantStore)"]
    A --> D["模块 3: 纯 Java 无线 ADB 与命令台<br>(NsdManager + SPAKE2 + mTLS 1.3)"]
    B --> E["SystemSettingsHelper<br>(Settings.Secure / WRITE_SECURE_SETTINGS)"]
    C --> E
    C -- "私有 Settings.System 电源键 / cmd role" --> D
    D -- "pm grant / settings put system / 任意命令" --> F["本机 127.0.0.1 adbd"]
    A -. "仅手动触发检查更新" .-> G["GitHub Releases API"]
```

---

## 安装与构建

### 1. 直接下载 APK（推荐）

前往 [GitHub Releases](https://github.com/ToruOlenyeva/android-system-switcher/releases/latest) 下载最新的 `android-system-switcher-v2.0.0.apk` 并安装到手机。

### 2. 可选：零 Gradle 从源码构建

仅需安装 JDK 17+ 与 Android SDK（`android-34` 及以上平台 + Build-Tools），无需 Gradle：

<b>Windows (PowerShell)</b>:
```powershell
.\build.ps1
```

<b>Windows (CMD)</b>:
```cmd
powershell -ExecutionPolicy Bypass -File .\build.ps1
```

<b>macOS / Linux</b>:
```bash
chmod +x build.sh && ./build.sh
```

产物位于 `dist/android-system-switcher-v2.0.0.apk`。

---

## 详细使用指南

### 1. 首次一次性授权（免电脑无线 ADB 或电脑 USB 兜底）

> <b>为什么需要一次外部授权？</b>：`WRITE_SECURE_SETTINGS` 属于 Android 保护级系统权限，系统禁止任何应用在机身内部弹窗请求「允许」，必须由用户通过 `pm grant` 外部签发一次。<b>任选下方「方式 A（纯手机内置无线 ADB）」或「方式 B（电脑 USB）」之一完成一次即可，此后可放心关闭无线调试与开发者选项，权限永久保留。</b>

#### 跨品牌前置调试开关对照表

| 品牌 / 系统 | 需临时开启的开发者选项开关 |
| :--- | :--- |
| <b>小米 / Redmi / POCO（HyperOS / MIUI）</b> | 「无线调试」或「USB 调试」，并<b>同步开启「USB 调试（安全设置）」</b> |
| <b>OPPO / 一加 / 真我（ColorOS）</b> | 「无线调试」或「USB 调试」，并开启<b>「禁止权限监控」</b> |
| <b>vivo（OriginOS）/ 荣耀（MagicOS）</b> | 「无线调试」或「USB 调试」 |
| <b>Pixel / 三星 / 类原生 AOSP</b> | 仅需开启「无线调试」或「USB 调试」 |

#### 方式 A：纯手机免电脑自助授权（推荐，内置无线 ADB）

1. 打开「系统切换台」，左右滑动（或点击顶栏）切换至 <b>「无线 ADB」</b> 标签页。
2. 先点击 <b>「配对通知」</b>（首次使用请允许通知权限），系统通知栏会驻留一条带应用图标的配对回复通知。
3. 点击 <b>「打开无线调试」</b>，系统设置会以<b>独立任务窗口</b>打开开发者选项并自动滚动高亮「无线调试」；按上表开启必要开关后，进入「无线调试」-> <b>「输入配对码配对设备」</b>，保持该弹窗停留不要切走。
4. 下拉通知栏，<b>单击通知右侧的 `⌄` 展开箭头</b>（无需长按；切记不要点通知切走配对弹窗，Android 17 上任意抢占焦点的 Activity 都会让系统关闭配对端口），点击 <b>「输入配对码」</b> 填入 6 位配对码并发送。
5. 若偏好<b>分屏模式</b>，可将「系统切换台」与「无线调试」左右/上下分屏，mDNS 会自动探测并回填配对端口与连接端口，填入 6 位码点「配对」即可自动完成配对与自授权限。
6. 局域网若存在 AP 隔离导致 mDNS 探测不到端口，可在「端口」栏手动填入弹窗上的配对端口，并在「高级与离线命令」中手动锁定连接端口。
7. 确认顶部绿色徽章变为 <b>「● 已授权」</b> 后，即可放心关闭「无线调试」与「开发者选项」。

#### 方式 B：通过电脑 USB 线一次性授权（离线兜底）

1. 若电脑尚未安装 ADB，先下载官方 [Android SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools) 并解压。
2. 按上表临时开启手机对应调试开关，用数据线连接电脑并在手机弹窗点「允许 USB 调试」。
3. 在终端执行以下对应命令：

<b>Windows (PowerShell)</b>:
```powershell
adb shell pm grant io.github.toruolenyeva.sysswitcher android.permission.WRITE_SECURE_SETTINGS
```

<b>Windows (CMD)</b>:
```cmd
adb shell pm grant io.github.toruolenyeva.sysswitcher android.permission.WRITE_SECURE_SETTINGS
```

<b>macOS / Linux</b>:
```bash
adb shell pm grant io.github.toruolenyeva.sysswitcher android.permission.WRITE_SECURE_SETTINGS
```

#### 授权生效与权限生命周期

| 常见场景 | 权限是否保留 | 是否需要重新授权 |
| :--- | :--- | :--- |
| <b>正常关机 / 重启手机</b> | 永久保留 | 无需 |
| <b>关闭 USB 调试、无线调试与开发者选项</b> | 永久保留 | 无需 |
| <b>覆盖升级安装本应用新版 APK</b> | 永久保留 | 无需 |
| <b>系统 OTA 大版本 / 安全补丁升级</b> | 永久保留 | 无需（若默认服务被重置，点「重刷配置」即可） |
| <b>从 v1.0.0 升级至 v2.0.0</b> | 需授权一次 | 因包名变更，授完新包后卸载旧包 `credswitcher` |
| <b>更换新手机 / 卸载重装 / 恢复出厂设置</b> | 需重新授权 | 再执行一次方式 A 或方式 B 即可 |

---

### 2. 通行密钥与自动填充（Passkey）

- <b>设置首选服务</b>：在「首选服务」卡片点选主力密码管理器（如 Bitwarden），应用会自动写入 `credential_service_primary`、将其同步加入 `credential_service` 多选列表，并联动同一包名的 `autofill_service`。
- <b>多选其他服务共存</b>：在「其他服务」卡片自由拨动开关，可同时启用 Bitwarden、Keyguard、Edge、Google 密码管理工具等多个提供方；关闭当前首选服务对应的开关会自动清空首选指针，防止状态不一致。
- <b>应对 OTA / 安全中心重置</b>：点击底部蓝色按钮 <b>「重刷配置」</b> 即可瞬间全量覆写 3 项系统配置；若检测到已卸载残缺组件指针，顶部会出现黄色告警卡片，点击 <b>「清理失效指针」</b> 即可修复。
- <b>自动填充微调与底层快照</b>：若希望 Passkey 与普通密码框填充使用不同服务，展开 <b>「自动填充微调」</b> 单独指定；展开 <b>「底层配置」</b> 可查看直读 / 镜像来源及原始键值并一键复制快照。

### 3. 数字助理与长按电源键（Assistant）

- <b>切换数字助理</b>：动态扫描本机所有实现 `VoiceInteractionService` 的应用（如 Conduit、Home Assistant、Google、超级小爱）。点选后自动写入 `voice_interaction_service` 与 `assistant`，并<b>解析元数据同步绑定同包名的 `voice_recognition_service`</b>（选回超级小爱时自动配对回 `com.xiaomi.mibrain.speech/.asr.AsrService`）。
- <b>HyperOS 防一键清理误杀</b>：若检测到第三方助理混搭了小米默认语音识别服务，顶部会出现黄色告警卡片，点击 <b>「修复防误杀绑定」</b> 即可一键配对修复；TTS 朗读仍独立保持小米语音合成。
- <b>小米长按电源键修复 / 跨品牌适配</b>：`long_press_power_key` 与 `long_press_power_launch_xiaoai` 属于受保护的系统私有键。小米机型若检测到仍被小爱接管，临时开启无线调试后点击 <b>「修复电源键」</b> 即可一键恢复（并同步 `cmd role` 默认助理角色）；非小米机型自动隐藏小米私有诊断，仅保留通用的 <b>「同步助理」</b> 按钮。

### 4. 无线 ADB 与自定义 Shell 命令台（Wireless ADB）

- <b>快捷芯片</b>：无线调试处于连接态（徽章显示绿色 `● 已连接 :端口`）时，可一键点击 <b>「自授权限」</b>、<b>「修电源键 / 同步助理」</b> 或 <b>「id」</b> 测试通道。
- <b>任意 Shell 命令台</b>：在输入框直接输入任意 Shell 命令（如 `uname -r`、`settings get global adb_wifi_enabled`），点击 <b>「执行」</b> 即可通过本机 `127.0.0.1` mTLS 1.3 回环通道执行；输出框支持文本选择与 <b>「复制」「清空」</b>。
- <b>高级与离线命令</b>：展开后可手动锁定无线调试连接端口（规避 AP 隔离）或一键复制电脑 USB 授权命令。

### 5. 手势、显示密度、帮助与设置页（Settings & Help）

- <b>左右滑动切换</b>：在任意模块空白区域左右拖动即可跟手切换模块，顶部蓝色滑块实时联动平移。
- <b>简洁 / 详细双模式</b>：在顶栏点击 <b>「设置」</b> ->「界面密度」切换。默认 <b>简洁模式</b> 仅显示图标与应用名（同名服务自动附短区分名）；切换 <b>详细模式</b> 后各模块统一显示简洁应用包名、完整授权胶囊与各区引导文案（含无线 ADB 三步指引）。
- <b>动效开关 / 语言 / 内置模块</b>：在设置页可一键关闭滑页、滑块、展开折叠与按压微动效；支持「跟随系统 / 中文 / EN」三档语言；「内置模块」可按需隐藏不使用的模块（至少保留一个）。
- <b>全屏帮助页与手动更新</b>：点击顶栏 <b>「帮助」</b> 进入与主界面深浅配色完全一致的全屏 FAQ 页面（自动将当前模块 FAQ 排在最上方）；在设置页点击 <b>「检查更新」</b> 可手动查询 GitHub Releases 并拉起系统 `DownloadManager` 下载安装，项目主页与协议详情位于 <b>「关于系统切换台」</b> 弹窗内。

---

## 常见问题（FAQ）

- <b>为何有时 Passkey 仍弹出谷歌密码管理器？</b>：经对 HyperOS 4 `MiuiCredentialManager` 逆向实测，小米自带的选择器裁剪了锁定状态的「点击解锁密码库」认证项；当开启的服务均处于锁定状态或没有对应网站密钥时，小米选择器会以错误码静默取消，浏览器随即退回谷歌密码管理器兜底。保持密码管理器处于<b>已解锁</b>状态并授予自启动、无限制省电与后台锁定即可恢复正常。
- <b>为何有时直接弹单条确认，有时弹出多选列表？</b>：系统仅在已开启且<b>已解锁并存有当前站点密钥</b>的提供方达到 <b>2 个及以上</b> 时展示多选列表；仅 1 条可用密钥时直接展示单条确认框。
- <b>从 v1.0.0 升级需要注意什么？</b>：因 v2.0.0 更换了包名 `io.github.toruolenyeva.sysswitcher`，需与旧包并存完成一次授权（推荐使用内置无线 ADB 免电脑自授），随后卸载旧包 `credswitcher`；系统 `autofill_service` 与数字助理配置会自动识别对齐。
- <b>切换数字助理会影响小爱 TTS 朗读吗？</b>：不会。TTS 引擎由独立键 `tts_default_synth` 控制，仍保持小米语音合成。
- <b>为什么点击配对通知主体不会跳转新弹窗？</b>：真机实测 Android 17 / HyperOS 4 上任何抢占焦点的 Activity（即使透明）都会触发 `WirelessDebuggingFragment` 暂停并立刻关闭监听中的配对端口。因此通知刻意不设跳转，下拉后单击右侧 `⌄` 展开按钮即可无损弹出「输入配对码」输入框。
- <b>局域网存在 AP 隔离或担心联网隐私怎么办？</b>：AP 隔离环境下可在「配对与连接」手填配对端口并在「高级与离线命令」手动锁定连接端口；日常功能与无线 ADB 严格限定在本机 `127.0.0.1` 回环与局域网 mDNS，仅手动点击「检查更新」时访问 GitHub Releases API。

---

## 官方技术文档中心

| 模块名称 | 说明与技术细节 | 链接 |
| :--- | :--- | :--- |
| <b>系统架构设计</b> | 模块化分层、Ed25519 SPAKE2 / mTLS 1.3 协议字节契约、`Settings.Secure` 镜像与 HyperOS 防误杀分析 | [查看架构文档](docs/ARCHITECTURE.md) |
| <b>版本更新日志</b> | `v2.0.0` 与 `v1.0.0` 完整变更记录 | [查看更新日志](CHANGELOG.md) |
| <b>开源许可协议</b> | MIT 开源协议文本 | [查看协议](LICENSE) |

---

## 贡献与共创团队

- <b>[Toru Olenyeva](https://github.com/ToruOlenyeva)</b>
- <b>[Google Antigravity](https://antigravity.google/)</b>

---

## 开源协议

本项目基于 [<b>MIT License</b>](LICENSE) 开源。

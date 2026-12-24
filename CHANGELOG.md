# Changelog

## [v2.0.0] - 2026-12-24

### Added
- <b>原生水平滑页与无割裂动效（`ModulePagerView`）</b>：零依赖基于 `OverScroller` + `VelocityTracker` 实现模块间<b>左右跟手滑动切换</b>，顶部标签栏升级为实时随手平移的滑块指示器；折叠卡片弃用易裂边的 `LayoutTransition`，改用逐帧 `ValueAnimator` 高度裁切展开（配合圆角标题水波纹），按钮与胶囊带轻量按压缩放反馈，全部动效可于设置页一键关闭。
- <b>精简双卡设置页（`SettingsActivity` + `AppPrefs`）与手动检查更新（`AppUpdater`）</b>：主页顶栏调整为「帮助」「设置」（内置模块开关收口在设置页中）；设置页收敛为「显示与交互」「应用与支持」两张卡片，移除重复底部简介与独立主页行，项目主页入口移入自定义主题「关于系统切换台」弹窗。点击「检查更新」与切换动效开关均采用就地更新（零整页闪烁），更新检查仅手动触发 GitHub Releases API（仓库地址已同步更新为 `ToruOlenyeva/android-system-switcher`）。
- <b>全屏帮助与常见问题页（`HelpActivity`）</b>：由系统 `AlertDialog` 升级为与主界面/设置页配色完全统一的独立全屏页面，彻底消除深色模式下系统弹窗暖灰断层，统一中性边框（无高亮蓝框）并按当前模块置顶展示完整三大模块 FAQ；同步移除三大模块折叠卡内的重复帮助文字与 FAQ 按钮（「底层配置与帮助」收敛为「底层配置」）。
- <b>模块化按需开关架构（`ModuleRegistry`）</b>：原地升级为「系统切换台（System Switcher）」，采用更契合多模块定位的新包名 `io.github.toruolenyeva.sysswitcher` 与独立配置名 `sys_switcher_state`（v1.0.0 旧版用户可通过内置无线 ADB 一次自助授权后卸载旧包 `credswitcher`）；右上角新增「模块」管理弹窗，支持按需启用/隐藏「通行密钥」「数字助理」「无线 ADB」三大内置模块。
- <b>数字助理与长按电源键模块（`modules/assistant/`）</b>：动态枚举本机 `VoiceInteractionService` 与 `RecognitionService`（支持 Conduit、超级小爱、Home Assistant、Google 等）；切换数字助理时自动解析 `<voice-interaction-service>` 元数据并联动绑定同包名 `voice_recognition_service`，根治 HyperOS 一键清理强杀 `com.xiaomi.mibrain.speech` 导致清空第三方助理的问题。通过 `AssistantStore.isXiaomiDevice()` 区分小米与非小米机型：小米机型展示防清理与 `long_press_power_key` / `long_press_power_launch_xiaoai` 诊断并提供无线 ADB 一键修复，非小米机型自动隐藏小米私有项并回退为通用 `cmd role` 助理角色同步。
- <b>内置纯 Java 无线 ADB 引擎（`core/adb/`）</b>：零 NDK、零 Conscrypt/BouncyCastle 第三方依赖，完整实现 BoringSSL 兼容的 Ed25519 SPAKE2 配对、`android.net.ssl.SSLSockets.exportKeyingMaterial` 密钥导出、AES-128-GCM `PeerInfo` 交换、自定义 `X509ExtendedKeyManager` mTLS 1.3 通道与 `CNXN`/`STLS`/`OPEN`/`WRTE` Shell 执行。支持 `NsdManager` mDNS 自动探测配对/连接端口、手动端口兜底与内联自定义 Shell 命令台（支持快捷按钮、任意命令执行、结果选择与「复制」「清空」）。

### Changed
- <b>简洁去包名 / 详细统一包名</b>：简洁模式下通行密钥、自动填充、数字助理与语音识别列表隐藏包名副标题，仅保留图标与垂直居中的应用名称（同名服务自动附短区分名）；切换「详细模式」后全模块统一显示应用包名（同包多服务附加短类名区分），完整组件路径保留在「底层配置」快照中。
- <b>全新扁平双开关矢量图标</b>：重绘 `assets/logo.svg`、`res/drawable/ic_launcher_foreground.xml` 与兼容版 `res/drawable/ic_launcher.xml`，采用 `#1677FF` 纯色圆角底与反相双切换胶囊，直观对应多模块切换台定位。
- <b>免长按 `MessagingStyle` 配对通知（带应用图标去字母圆标）</b>：通知采用 `Notification.MessagingStyle` + `CATEGORY_MESSAGE` + `SEMANTIC_ACTION_REPLY` + `RemoteInput`（移除 `contentIntent` 防切走配对弹窗），并为 `Person` 显式绑定 `R.drawable.ic_launcher` 图标，彻底消除系统生成的粉色 `A` 首字母圆标，同时在 HyperOS 4 上保留右侧 `⌄` 免长按展开按钮。
- <b>独立窗口跳转与无线调试定位</b>：新增 `UiKit.launchSettingsNewTask()`，使用 `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TOP`（分屏态附加 `FLAG_ACTIVITY_LAUNCH_ADJACENT`）将系统设置打开为独立任务窗口；「打开无线调试」优先尝试 `android.settings.WIRELESS_DEBUGGING_SETTINGS`，回退至 `ACTION_APPLICATION_DEVELOPMENT_SETTINGS` 并携带 `:settings:fragment_args_key="toggle_adb_wireless"`，实测在 HyperOS 4 上可自动滚动并高亮「无线调试」条目。
- <b>界面密度可选与跨品牌适配</b>：默认简洁模式收敛冗余说明与次要折叠项，设置页切换「详细模式」即可恢复副标题、各区引导文案与无线 ADB 步骤提示。
- <b>包结构分层重构</b>：拆分为 `core/settings/`、`core/module/`、`core/adb/`、`core/update/`、`modules/passkey/`、`modules/assistant/` 与 `ui/`，延续纯原生零 Gradle 构建流水线（APK 约 `101 KB`），纯色扁平视觉、零 Emoji 图标、自动深浅主题与中英双语实时切换。
- <b>权限透明化</b>：为支持本机 `127.0.0.1` 无线 ADB 回环通信与局域网 mDNS 发现，以及手动检查 GitHub Releases 更新与拉起 APK 安装，新增 `INTERNET`、`ACCESS_NETWORK_STATE`、`POST_NOTIFICATIONS` 与 `REQUEST_INSTALL_PACKAGES` 权限（无任何后台遥测或自动联网）。

## [v1.0.0] - 2026-11-22

### Added
- 离线单页控制面板，免 Root、免 Shizuku、零网络权限独立读写 Android 14–17 `Settings.Secure` 凭证与自动填充核心配置（`credential_service_primary`、`credential_service`、`autofill_service`）。
- 完整支持被 HyperOS 3/4、ColorOS、OriginOS 等定制系统隐藏或缺失的「其他服务」通行密钥多选开关，支持同时启用 Bitwarden、Keyguard、Google 密码管理工具等多个服务。
- 运行时中英双语切换（顶部 `EN` / `中文` 胶囊按钮）与系统语言自动跟随，配合系统级浅色 / 暗色主题与原生水波纹反馈。
- Android 15–17 列表读取受限镜像同步机制（基于 `SharedPreferences` 与可读的 `autofill_service` 首启引导）、无效/卸载残留服务指针探测与清理、以及「一键重刷配置到系统（修复 OTA 重置）」功能。
- 可折叠 HyperOS / 国产系统常见问题排查卡片（锁定态回退谷歌原因、单选/多选触发条件及权限持久化说明）。
- 零 Gradle 跨平台离线构建脚本（`build.ps1` / `build.sh`）与 GitHub Actions CI 自动构建工作流。

[English](README.en.md) | [简体中文](README.md)

<div align="center">
  <img src="assets/logo.svg" alt="Android System Switcher Logo" width="72" height="72" />
  <h1>Android System Switcher (v2.0.0)</h1>
  <p>
    <b>No-Root, No-Shizuku Modular System Switcher for Android 14–17 &amp; HyperOS</b><br>
    One-time grant, reboot persistent · Toggleable Passkey, Digital Assistant &amp; Power Key, and Pure-Java Local Wireless ADB modules.
  </p>
  <p>
    <a href="https://developer.android.com/training/sign-in/passkeys"><img src="https://img.shields.io/badge/Android-14--17%20%7C%20HyperOS%203%2F4-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 14-17 & HyperOS 3/4" /></a>
    <a href="AndroidManifest.xml"><img src="https://img.shields.io/badge/Network-127.0.0.1%20Loopback%20Only-brightgreen?style=flat-square" alt="Loopback Only Network" /></a>
    <a href="docs/ARCHITECTURE.en.md"><img src="https://img.shields.io/badge/Dependencies-Zero-blue?style=flat-square" alt="Zero Dependencies" /></a>
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-orange?style=flat-square" alt="MIT License" /></a>
    <a href="https://github.com/ToruOlenyeva/android-system-switcher/stargazers"><img src="https://img.shields.io/github/stars/ToruOlenyeva/android-system-switcher?style=flat-square&logo=github" alt="GitHub Stars" /></a>
  </p>
</div>

> <b>Modular evolution of Android Credential Switcher</b>: Starting in v2.0.0, the app adopts package ID `io.github.toruolenyeva.sysswitcher` (`android-system-switcher-v2.0.0.apk`) to match its multi-module scope. v1.0.0 users can grant `WRITE_SECURE_SETTINGS` once via the built-in Wireless ADB tab and then uninstall the legacy `credswitcher` package.

---

## Key Features

- <b>On-Demand Toggleable Modules</b>: Tap "Modules" in the header to enable or hide built-in modules (Passkey / Assistant / Wireless ADB) anytime.
- <b>Module 1 · Passkey &amp; Autofill Switcher</b>: Restores missing "Additional services" toggles on HyperOS 3/4, ColorOS, and OriginOS with Preferred + Additional coordination, Android 15–17 mirror sync, stale pointer cleanup, and one-tap OTA re-apply.
- <b>Module 2 · Digital Assistant &amp; Long-Press Power Key</b>: Dynamically discovers installed `VoiceInteractionService` and `RecognitionService` apps (Conduit, Super XiaoAi, Home Assistant, Google, etc.) and automatically pairs matching `voice_recognition_service` metadata to eliminate HyperOS `OneKeyClean` force-stop wipes. Uses `AssistantStore.isXiaomiDevice()` for cross-brand adaptation: Xiaomi devices display `long_press_power_key` / `long_press_power_launch_xiaoai` diagnostics and one-tap repair, while non-Xiaomi devices hide Xiaomi-only items and fall back to generic `cmd role` assistant role sync.
- <b>Module 3 · Built-in Pure-Java Local Wireless ADB &amp; Shell Console</b>: Zero PC, zero Shizuku, zero NDK `.so`, and zero external crypto JARs. Implements BoringSSL-compatible Ed25519 SPAKE2 pairing, `SSLSockets.exportKeyingMaterial`, AES-128-GCM `PeerInfo` exchange, mTLS 1.3 shell execution, `NsdManager` mDNS discovery, independent-window Settings deep-linking (auto-scrolling &amp; highlighting Wireless Debugging), focus-safe `MessagingStyle` notification pairing with app icon (no letter monogram, tap right-side `⌄` chevron to expose `Enter code` with zero long-press), and an <b>inline arbitrary Shell command console</b> with quick chips plus `Copy` / `Clear` output controls.
- <b>Swipe Pager, Seamless Fold Motion, Compact/Detailed Modes &amp; Settings</b>: Zero-dependency `ModulePagerView` supports horizontal swipe switching with a live sliding tab indicator; collapsible cards use frame-by-frame `ValueAnimator` height clipping (zero split seams), toggleable in Settings. Top bar exposes `Help` &amp; `Settings` (module toggles live inside Settings). Compact mode hides package names while Detailed mode shows unified package names and guidance copy. Full-screen `HelpActivity` matches native Day/Night surfaces, and Settings is streamlined into 2 cards featuring zero-flicker manual GitHub Releases updates and a custom About dialog (with Homepage link).
- <b>Minimal Flat Bilingual UI &amp; Dual-Toggle Icon</b>: Zero-Gradle build producing a `101 KB` APK with a flat `#1677FF` dual-toggle vector launcher icon, single compact permission pill, zero emoji UI icons, and Day/Night adaptation.

---

## Permission Disclosure

- `WRITE_SECURE_SETTINGS`: Granted once via built-in Wireless ADB or PC USB to manage `Settings.Secure` Passkey and Assistant keys permanently.
- `INTERNET` / `ACCESS_NETWORK_STATE`: <b>Used strictly for `127.0.0.1` loopback ADB and local LAN mDNS by default</b>; contacts GitHub Releases API only when the user manually taps "Check for Updates". Zero background traffic or telemetry.
- `REQUEST_INSTALL_PACKAGES`: Used solely to launch the system installer when the user manually downloads a newer APK from GitHub Releases.
- `POST_NOTIFICATIONS`: Posts the optional local `RemoteInput` notification for replying with the 6-digit pairing code directly from Wireless Debugging settings.
- `QUERY_ALL_PACKAGES`: Paired with `<queries>` to discover installed credential managers, voice assistants, and recognition services.

---

## Architecture Overview

```mermaid
flowchart TD
    A["MainActivity + ModuleRegistry<br>(Toggleable Built-in Modules)"] --> B["Module 1: Passkey & Autofill<br>(CredentialStore)"]
    A --> C["Module 2: Digital Assistant<br>(AssistantStore)"]
    A --> D["Module 3: Pure-Java Local ADB<br>(NsdManager + SPAKE2 + mTLS 1.3)"]
    B --> E["SystemSettingsHelper<br>(Settings.Secure / WRITE_SECURE_SETTINGS)"]
    C --> E
    C -- "Protected Settings.System repair" --> D
    D -- "pm grant / settings put system" --> F["Local 127.0.0.1 adbd"]
```

---

## Quick Start

### 1. Build from Source (Zero Gradle)

Requires JDK 17+ and Android SDK (platform `android-34`+ and Build-Tools):

<b>Windows (PowerShell)</b>:
```powershell
.\build.ps1
```

<b>macOS / Linux</b>:
```bash
chmod +x build.sh && ./build.sh
```

Output: `dist/android-system-switcher-v2.0.0.apk`.

### 2. PC-Free On-Device Grant (Built-in Wireless ADB)

1. Open the "Wireless ADB" tab in System Switcher.
2. Tap "Wireless Debug" to launch Settings in its own task window, auto-scrolling to and highlighting Wireless Debugging (on Xiaomi also enable "USB debugging (Security settings)"; on ColorOS disable permission monitoring; Pixel/Samsung need Wireless Debugging only).
3. Tap "Pair Notif", then open "Pair device with pairing code" inside Wireless Debugging. Pull down the shade, tap the <b>right-side `⌄` chevron</b> (no long-press needed, keeps the pairing dialog alive without stealing focus), and tap "Enter code" to reply with the 6-digit code—or use split-screen directly.
4. Once the green `● Granted` pill appears, turn off Wireless Debugging and Developer Options.

### 3. Offline PC USB Fallback

```bash
adb shell pm grant io.github.toruolenyeva.sysswitcher android.permission.WRITE_SECURE_SETTINGS
```

---

## FAQ

- <b>What should v1.0.0 users note when upgrading?</b>: Because v2.0.0 adopts package ID `io.github.toruolenyeva.sysswitcher`, install it alongside v1.0.0, grant `WRITE_SECURE_SETTINGS` once (PC-free via the built-in Wireless ADB tab), and then uninstall the legacy `credswitcher` package; existing `autofill_service` and assistant settings align automatically.
- <b>Does switching Digital Assistant affect Xiaomi TTS?</b>: No. Speech synthesis is controlled by the independent `tts_default_synth` key and remains on Xiaomi TTS.
- <b>What if LAN AP isolation blocks mDNS port discovery?</b>: Enter the pairing port directly in the Pairing card and lock the Wireless Debugging connect port inside Advanced &amp; PC Fallback to bypass mDNS.
- <b>Why does HyperOS 4 occasionally fall back to Google when a password vault is locked?</b>: The built-in selector filters locked third-party credential cards. Allow autostart, remove battery restrictions, and unlock your password manager before authenticating.

---

## Documentation Matrix

| Module | Description | Link |
| :--- | :--- | :--- |
| <b>System Architecture</b> | Layered package map, Ed25519 SPAKE2 / mTLS 1.3 protocol details, HyperOS OneKeyClean anti-wipe pairing | [View Architecture](docs/ARCHITECTURE.en.md) |
| <b>Changelog</b> | `v2.0.0` and `v1.0.0` release history | [View Changelog](CHANGELOG.md) |
| <b>License</b> | MIT License full text | [View License](LICENSE) |

---

## Contributors & Credits

- <b>[Toru Olenyeva](https://github.com/ToruOlenyeva)</b>
- <b>[Google Antigravity](https://antigravity.google/)</b>

---

## License

Licensed under the [<b>MIT License</b>](LICENSE).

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
    <a href="AndroidManifest.xml"><img src="https://img.shields.io/badge/Network-Loopback%20%2B%20Manual%20Update-brightgreen?style=flat-square" alt="Loopback + Manual Update Only" /></a>
    <a href="docs/ARCHITECTURE.en.md"><img src="https://img.shields.io/badge/Dependencies-Zero-blue?style=flat-square" alt="Zero Dependencies" /></a>
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-orange?style=flat-square" alt="MIT License" /></a>
    <a href="https://github.com/ToruOlenyeva/android-system-switcher/stargazers"><img src="https://img.shields.io/github/stars/ToruOlenyeva/android-system-switcher?style=flat-square&logo=github" alt="GitHub Stars" /></a>
  </p>
</div>

> <b>Modular evolution of Android Credential Switcher</b>: Starting in v2.0.0, the app adopts package ID `io.github.toruolenyeva.sysswitcher` and repository `ToruOlenyeva/android-system-switcher` (`android-system-switcher-v2.0.0.apk`). v1.0.0 users can grant `WRITE_SECURE_SETTINGS` once via the built-in Wireless ADB tab and then uninstall the legacy `credswitcher` package.

<div align="center">
  <img src="assets/preview-zh.png" width="880" alt="Android System Switcher real-device UI preview (Passkey, Digital Assistant, Settings, Help & FAQ)" />
</div>

---

## Key Features

- <b>On-Demand Modules &amp; Horizontal Swipe Pager</b>: Zero-dependency `ModulePagerView` supports smooth horizontal swipe switching with a live sliding tab indicator; the top bar exposes `Help` &amp; `Settings`, while module toggles live inside Settings so unused tabs stay hidden.
- <b>Module 1 · Passkey &amp; Autofill Switcher</b>: Restores missing "Additional services" toggles on HyperOS 3/4, ColorOS, OriginOS, and MagicOS with Preferred + Additional coordination, Android 15–17 read-restriction mirror sync, broken pointer cleanup, and one-tap OTA re-apply.
- <b>Module 2 · Digital Assistant &amp; Long-Press Power Key</b>: Dynamically discovers installed `VoiceInteractionService` and `RecognitionService` apps (Conduit, Home Assistant, Google, Super XiaoAi, etc.). Automatically pairs matching `voice_recognition_service` metadata to eliminate HyperOS `OneKeyClean` wipes, displays Xiaomi-only power-key diagnostics with one-tap Wireless ADB repair, and falls back to generic `cmd role` sync on non-Xiaomi devices.
- <b>Module 3 · Built-in Pure-Java Local Wireless ADB &amp; Shell Console</b>: Zero PC, zero Shizuku, zero NDK `.so`, and zero external crypto JARs. Implements BoringSSL-compatible Ed25519 SPAKE2 pairing, `SSLSockets.exportKeyingMaterial`, AES-128-GCM `PeerInfo` exchange, mTLS 1.3 shell execution, `NsdManager` mDNS discovery, independent-window Settings deep-linking, focus-safe `MessagingStyle` notification pairing with app icon, and an <b>inline arbitrary Shell command console</b>.
- <b>Compact/Detailed Modes, Seamless Fold Motion &amp; 2-Card Settings</b>: Collapsible cards use frame-by-frame `ValueAnimator` height clipping (zero split seams), toggleable in Settings. <b>Compact mode</b> shows icons and app names only; <b>Detailed mode</b> displays unified package names and guidance copy. Includes full-screen Help &amp; FAQ, `System / Chinese / EN` language options, custom About dialog, and <b>manual-only</b> GitHub Releases updates.
- <b>Ultra-Lightweight &amp; Zero External Dependencies</b>: Zero Gradle, zero AndroidX / Compose, zero background telemetry (~`101 KB` APK) with a flat `#1677FF` dual-toggle vector icon and adaptive Day/Night surfaces.

---

## Comparison

| Dimension | Android System Switcher (v2.0.0) | Shizuku-Based Tools | Root / LSPosed Modules |
| :--- | :--- | :--- | :--- |
| <b>Root Access</b> | Not required | Not required | Required |
| <b>Shizuku Daemon</b> | Not required | Required (re-activate every reboot) | Not required |
| <b>PC-Free On-Device Grant</b> | Built-in pure-Java Wireless ADB | Requires Shizuku / LADB helper | N/A |
| <b>Disable Developer Options</b> | Safe right after one-time grant | Breaks when Wireless Debugging stops | Supported |
| <b>Passkey + Assistant + Shell Console</b> | All-in-one toggleable modules | Requires multiple separate apps | Hook-module dependent |
| <b>Locked-Vault Fallback Fix</b> | Diagnostics &amp; guidance | Unsupported | Supported (via picker hook) |
| <b>Network &amp; APK Size</b> | Loopback default, manual update (~`101 KB`) | Often checks network (multi-MB) | Depends on LSPosed |

---

## Permission Disclosure

- `WRITE_SECURE_SETTINGS`: Granted once via built-in Wireless ADB or PC USB to manage `Settings.Secure` Passkey and Assistant keys permanently.
- `INTERNET` / `ACCESS_NETWORK_STATE`: <b>Used strictly for `127.0.0.1` loopback ADB and local LAN mDNS by default</b>; contacts GitHub Releases API only when the user manually taps "Check for Updates". Zero background traffic or telemetry.
- `REQUEST_INSTALL_PACKAGES`: Used solely to launch the system installer when the user manually downloads a newer APK from GitHub Releases.
- `POST_NOTIFICATIONS`: Posts the optional local `RemoteInput` notification for replying with the 6-digit pairing code without leaving the Wireless Debugging dialog.
- `QUERY_ALL_PACKAGES`: Paired with `<queries>` to discover installed credential managers, voice assistants, and recognition services.

---

## Architecture Overview

```mermaid
flowchart TD
    A["MainActivity + ModulePagerView<br>(Swipe Pager / Module Toggles in Settings)"] --> B["Module 1: Passkey & Autofill<br>(CredentialStore)"]
    A --> C["Module 2: Digital Assistant<br>(AssistantStore)"]
    A --> D["Module 3: Pure-Java Wireless ADB & Shell<br>(NsdManager + SPAKE2 + mTLS 1.3)"]
    B --> E["SystemSettingsHelper<br>(Settings.Secure / WRITE_SECURE_SETTINGS)"]
    C --> E
    C -- "Protected Settings.System / cmd role" --> D
    D -- "pm grant / settings put system / custom cmd" --> F["Local 127.0.0.1 adbd"]
    A -. "Manual Update Check Only" .-> G["GitHub Releases API"]
```

---

## Installation &amp; Build

### 1. Download APK (Recommended)

Grab the latest `android-system-switcher-v2.0.0.apk` from [GitHub Releases](https://github.com/ToruOlenyeva/android-system-switcher/releases/latest) and install it on your device.

### 2. Optional: Build from Source (Zero Gradle)

Requires JDK 17+ and Android SDK (platform `android-34`+ and Build-Tools):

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

Output: `dist/android-system-switcher-v2.0.0.apk`.

---

## Detailed Usage Guide

### 1. One-Time Grant (PC-Free Wireless ADB or PC USB Fallback)

> <b>Why is an external grant required?</b>: `WRITE_SECURE_SETTINGS` is a protected Android permission that apps cannot request via an in-app popup. Grant it once using either <b>Method A (built-in Wireless ADB)</b> or <b>Method B (PC USB)</b>; afterwards you can safely turn off Wireless Debugging and Developer Options permanently.

#### Brand-Specific Prerequisite Switches

| Brand / ROM | Developer Options Switches to Enable Briefly |
| :--- | :--- |
| <b>Xiaomi / Redmi / POCO (HyperOS / MIUI)</b> | Wireless/USB debugging <b>plus "USB debugging (Security settings)"</b> |
| <b>OPPO / OnePlus / Realme (ColorOS)</b> | Wireless/USB debugging <b>plus "Disable permission monitoring"</b> |
| <b>vivo (OriginOS) / Honor (MagicOS)</b> | Wireless/USB debugging |
| <b>Pixel / Samsung / AOSP</b> | Wireless/USB debugging only |

#### Method A: PC-Free On-Device Grant (Recommended)

1. Open System Switcher and swipe (or tap the top bar) to the <b>Wireless ADB</b> tab.
2. Tap <b>Pair Notif</b> (grant notification permission on first use) to post the local pairing notification with the app icon.
3. Tap <b>Wireless Debug</b> to open Settings in its own task window, auto-scrolling to and highlighting Wireless Debugging. Enable the required switches from the table above, open <b>Pair device with pairing code</b>, and keep that dialog open.
4. Pull down the notification shade and tap the <b>right-side `⌄` chevron</b> (no long-press needed; do not tap the notification body to switch away from the pairing dialog, as Android 17 closes the pairing port whenever another Activity takes focus). Tap <b>Enter code</b>, type the 6-digit code, and send.
5. Alternatively, open System Switcher and Wireless Debugging in <b>split-screen</b>: mDNS auto-fills both pairing and connect ports; enter the 6-digit code and tap <b>Pair</b>.
6. If LAN AP isolation blocks mDNS, type the pairing port manually in the Pairing card and lock the connect port inside <b>Advanced &amp; PC Fallback</b>.
7. Once the top green pill reads <b>● Granted</b>, turn off Wireless Debugging and Developer Options.

#### Method B: PC USB Cable Fallback (Offline)

1. Install official [Android SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools) if ADB is not yet installed.
2. Enable the required switches from the table above, connect via USB, and approve the USB debugging prompt.
3. Run the matching command:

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

#### Grant Persistence Lifecycle

| Scenario | Permission Retained? | Re-Grant Needed? |
| :--- | :--- | :--- |
| <b>Normal reboot / shutdown</b> | Permanently retained | No |
| <b>Turn off USB/Wireless Debugging &amp; Developer Options</b> | Permanently retained | No |
| <b>In-place APK upgrade</b> | Permanently retained | No |
| <b>Android OTA / security patch</b> | Permanently retained | No (use Re-Apply if defaults reset) |
| <b>Upgrading from v1.0.0 to v2.0.0</b> | Grant new package once | Uninstall legacy `credswitcher` after granting |
| <b>New device / uninstall &amp; reinstall / factory reset</b> | Must re-grant | Run Method A or B once again |

---

### 2. Passkey &amp; Autofill

- <b>Preferred Provider</b>: Pick your primary password manager (e.g., Bitwarden) in Preferred. The app sets `credential_service_primary`, keeps it enabled in `credential_service`, and aligns `autofill_service` for the same package.
- <b>Additional Multi-Select</b>: Toggle any combination of Bitwarden, Keyguard, Edge, Google Password Manager, etc. Turning off the current preferred toggle cleanly clears the primary pointer to prevent state drift.
- <b>OTA Reset &amp; Broken Pointers</b>: Tap <b>Re-Apply</b> to rewrite all 3 keys instantaneously after an OTA reset. When uninstalled or broken component pointers are detected, tap <b>Clean Pointers</b> on the warning card.
- <b>Autofill Override &amp; Raw State</b>: Expand <b>Autofill Override</b> to assign a different provider solely for password forms; expand <b>Raw State</b> to inspect Live/Mirror sources and copy raw keys.

### 3. Digital Assistant &amp; Long-Press Power Key

- <b>Switch Assistant</b>: Discovers all installed `VoiceInteractionService` providers (Conduit, Home Assistant, Google, Super XiaoAi). Selecting one writes `voice_interaction_service` and `assistant`, and <b>automatically pairs matching `voice_recognition_service` metadata</b> (restoring `com.xiaomi.mibrain.speech/.asr.AsrService` when switching back to Super XiaoAi).
- <b>HyperOS OneKeyClean Anti-Wipe</b>: If a third-party assistant is mixed with Xiaomi's default recognition service, a warning card appears with one-tap <b>Fix Pairing</b>; Xiaomi TTS remains untouched.
- <b>Xiaomi Power Key Repair &amp; Cross-Brand Fallback</b>: `long_press_power_key` and `long_press_power_launch_xiaoai` are protected `Settings.System` keys. Xiaomi devices show hijacked-key diagnostics with one-tap <b>Repair Power Key</b> (also running `cmd role`); non-Xiaomi devices hide Xiaomi-specific items and show generic <b>Sync Role</b>.

### 4. Wireless ADB &amp; Arbitrary Shell Console

- <b>Quick Chips</b>: When connected (green `● Ready :port` badge), tap <b>Self-Grant</b>, <b>Power Key / Sync Role</b>, or <b>id</b> for instant checks.
- <b>Arbitrary Shell Console</b>: Type any shell command (e.g., `uname -r`, `settings get global adb_wifi_enabled`) and tap <b>Run</b> to execute over loopback `127.0.0.1` mTLS 1.3; output supports text selection plus <b>Copy</b> / <b>Clear</b>.
- <b>Advanced &amp; PC Fallback</b>: Lock the Wireless Debugging connect port (for AP-isolated Wi-Fi) or copy the PC USB grant command.

### 5. Gestures, Layout Modes, Help &amp; Settings

- <b>Horizontal Swipe Switching</b>: Drag left or right on any module to switch smoothly with a live sliding tab indicator.
- <b>Compact vs Detailed Mode</b>: Open <b>Settings</b> -> Layout Mode. <b>Compact</b> (default) hides package names and keeps only icons and app names (auto-disambiguating duplicate labels); <b>Detailed</b> displays unified package names, full permission pill, and section guidance (including the 3-step Wireless ADB guide).
- <b>Animations, Language &amp; Modules</b>: Toggle swipe/slider/fold/press animations, choose `System / Chinese / EN`, and enable or hide built-in modules (keeping at least one enabled).
- <b>Full-Screen Help &amp; Manual Updater</b>: Tap <b>Help</b> in the top bar to open the full-screen FAQ matching the app's native theme (placing your current module's FAQ first). Tap <b>Check for Updates</b> in Settings to manually query GitHub Releases and download/install via system `DownloadManager`. Homepage and license details live in the custom <b>About</b> dialog.

---

## FAQ

- <b>Why does HyperOS 4 occasionally fall back to Google for passkeys?</b>: Reverse engineering `MiuiCredentialManager` on HyperOS 4 shows it filters locked "Unlock vault" cards. When all enabled providers are locked or lack a passkey for the site, the selector cancels silently and browsers fall back to Google. Allow autostart, remove battery restrictions, and unlock your vault before authenticating.
- <b>Why does a single prompt sometimes appear instead of a picker list?</b>: Android shows a multi-provider picker only when <b>2 or more</b> enabled, unlocked providers hold a passkey for the current site.
- <b>What should v1.0.0 users note when upgrading?</b>: Because v2.0.0 uses package ID `io.github.toruolenyeva.sysswitcher`, install it alongside v1.0.0, grant `WRITE_SECURE_SETTINGS` once (via built-in Wireless ADB), and uninstall legacy `credswitcher`.
- <b>Does switching Digital Assistant affect Xiaomi TTS?</b>: No. Speech synthesis uses the independent `tts_default_synth` key and stays on Xiaomi TTS.
- <b>Why does tapping the pairing notification body not open a dialog?</b>: Live Android 17 / HyperOS 4 testing confirmed that launching any Activity—even translucent—pauses `WirelessDebuggingFragment` and closes the pairing port. Tap the right-side `⌄` chevron instead to reply inline without losing focus.
- <b>What if AP isolation blocks mDNS, and does the app access the internet?</b>: Enter the pairing port manually and lock the connect port under Advanced &amp; PC Fallback. Daily usage stays strictly on `127.0.0.1` loopback and LAN mDNS; GitHub Releases is contacted only when you manually tap Check for Updates.

---

## Documentation Matrix

| Module | Description | Link |
| :--- | :--- | :--- |
| <b>System Architecture</b> | Layered package map, Ed25519 SPAKE2 / mTLS 1.3 byte contracts, HyperOS OneKeyClean anti-wipe pairing | [View Architecture](docs/ARCHITECTURE.en.md) |
| <b>Changelog</b> | `v2.0.0` and `v1.0.0` release history | [View Changelog](CHANGELOG.md) |
| <b>License</b> | MIT License full text | [View License](LICENSE) |

---

## Contributors &amp; Credits

- <b>[Toru Olenyeva](https://github.com/ToruOlenyeva)</b>
- <b>[Google Antigravity](https://antigravity.google/)</b>

---

## License

Licensed under the [<b>MIT License</b>](LICENSE).

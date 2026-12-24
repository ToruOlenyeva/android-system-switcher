[English](ARCHITECTURE.en.md) | [简体中文](ARCHITECTURE.md)

# Android System Switcher Architecture (v2.0.0)

This document details the modular v2.0.0 architecture of System Switcher (formerly Android Credential Switcher), its `Settings.Secure` / `Settings.System` permission boundary, HyperOS `OneKeyClean` anti-wipe pairing, pure-Java zero-dependency Wireless ADB (TLS 1.3 + Ed25519 SPAKE2) engine, native swipe pager, and Settings/Update subsystem.

## 1. Modular Directory Layout

Built purely with standard Java and Android Framework APIs (zero Gradle, zero third-party JARs, zero NDK `.so`), adopting package ID `io.github.toruolenyeva.sysswitcher` in v2.0.0:

```
android-credential-switcher/
├── AndroidManifest.xml                  # v2.0.0 permissions, intent queries, activities & receiver
├── build.ps1 / build.sh                 # Zero-Gradle offline CLI build scripts
├── res/
│   ├── drawable/ & drawable-anydpi-v26/ # Flat dual-toggle adaptive vector icon (#1677FF)
│   └── values/ & values-zh/             # Localized app names (System Switcher / 系统切换台)
└── src/io/github/toruolenyeva/sysswitcher/
    ├── MainActivity.java                # Fixed chrome (Help/Settings), sliding tab bar, ModulePagerView host
    ├── Strings.java                     # Runtime EN/ZH dictionary (Settings, Detailed, FAQ, Updater)
    ├── UiKit.java                       # Palette, ValueAnimator fold motion, subtitle formatter, launchSettingsNewTask
    ├── core/
    │   ├── settings/
    │   │   ├── SystemSettingsHelper.java  # Settings.Secure/System I/O & component checks
    │   │   └── AppPrefs.java              # Animations, Compact/Detailed mode & language prefs
    │   ├── module/ModuleRegistry.java     # Toggleable module & active tab persistence
    │   ├── update/AppUpdater.java         # Manual-only GitHub Releases checker & DownloadManager installer
    │   └── adb/
    │       ├── AdbKeyPair.java            # Persistent RSA-2048, X.509v3 cert, 524B pubkey, custom KeyManager
    │       ├── Spake25519.java            # Pure-Java BoringSSL-compatible Ed25519 SPAKE2
    │       ├── AdbPairingClient.java      # TLS 1.3 pairing, exportKeyingMaterial, AES-128-GCM PeerInfo
    │       ├── AdbTlsClient.java          # CNXN / STLS upgrade & OPEN / WRTE / CLSE shell client
    │       ├── AdbMdnsDiscovery.java      # NsdManager dual mDNS pairing & connect discovery
    │       └── AdbPairingReceiver.java    # Non-exported MessagingStyle + app icon + RemoteInput handler
    ├── modules/
    │   ├── passkey/CredentialStore.java & PasskeyPanel.java     # Passkey & Autofill (unified pkgs + fold)
    │   └── assistant/AssistantStore.java & AssistantPanel.java  # Assistant, isXiaomiDevice & Power Key module
    └── ui/
        ├── ModulePagerView.java           # Zero-dependency swipe pager (OverScroller + VelocityTracker)
        ├── HelpActivity.java              # Full-screen solid-flat Help & FAQ page
        ├── SettingsActivity.java          # Streamlined 2-card Settings (mode, flicker-free motion/update, About dialog)
        └── AdbPanel.java                  # Wireless Debug deep-link, pairing notif, arbitrary Shell console
```

## 2. Passkey Module & Android 15–17 Read-Restriction Mirror

Uses `SharedPreferences("sys_switcher_state")` for mirrored provider and preference state (`initialized`, `mirrored_primary`, `mirrored_creds`, `ui_lang`, `ui_animations_enabled`, `ui_detailed_mode`, `mod_enabled_<id>`, `active_tab`):

- Uses three-tier resolution (`Settings.Secure` live read -> initialized mirror fallback -> first-launch `autofill_service` lookup) while writing live via `WRITE_SECURE_SETTINGS`.
- Probes every token via `PackageManager.getServiceInfo()` to flag and clean stale uninstalled service pointers.

## 3. Digital Assistant Module & HyperOS Anti-Wipe Pairing

On HyperOS 4, `OneKeyClean` only exempts `com.miui.voiceassist`. Mixing a 3rd-party `voice_interaction_service` with Xiaomi's `com.xiaomi.mibrain.speech/.asr.AsrService` causes OneKeyClean to wipe the 3rd-party assistant via `setCurInteractor(null)`.

- `AssistantStore.queryVoiceAssistants()` parses `android:recognitionService` from `<voice-interaction-service>` XML metadata.
- `selectAssistant()` atomically binds matching-package `voice_recognition_service` alongside `voice_interaction_service` and `assistant` (and restores `com.xiaomi.mibrain.speech/.asr.AsrService` when switching back to Super XiaoAi).
- Protected Xiaomi `Settings.System` keys (`long_press_power_key`, `long_press_power_launch_xiaoai`) cannot be written by 3rd-party apps. `AssistantStore.isXiaomiDevice()` hides Xiaomi-specific power-key and `OneKeyClean` diagnostics on non-Xiaomi devices and falls back to generic `cmd role add-role-holder android.app.role.ASSISTANT` role sync.

## 4. Pure-Java Wireless ADB Protocol Contracts

Matches BoringSSL `spake25519.cc` and AOSP `pairing_auth.cpp`, `aes_128_gcm.cpp`, `pairing_connection.cpp`, and `tls_connection.cpp` bit-for-bit:

| Stage | Verified Byte Contract (Android 17 `adbd`) |
| :--- | :--- |
| <b>TLS Exported Keying Material</b> | Android 12+ public `SSLSockets.exportKeyingMaterial(socket, "adb-label\0", null, 64)` (10 bytes incl. NUL; Conscrypt reflection fallback for API 30) |
| <b>SPAKE2 Role Names</b> | `"adb pair client\0"` / `"adb pair server\0"` (16 bytes incl. NUL) |
| <b>SPAKE2 Scalars &amp; Transcript</b> | `private_key = (rnd mod L) << 3`; `password_scalar = SHA-512(code \|\| ekm) mod L` with BoringSSL `+L/+2L/+4L` low-3-bit clearing hack; transcript hashes the <b>64-byte raw `SHA-512(password)`</b> |
| <b>AES-128-GCM Key &amp; Nonce</b> | HKDF-SHA256 empty salt, `info = "adb pairing_auth aes-128-gcm key"` (32 bytes, no NUL); 12-byte nonce with little-endian `uint64_t seq` at bytes `0..7` |
| <b>mTLS 1.3 Client Cert Selection</b> | Custom `X509ExtendedKeyManager` unconditionally returns our self-signed RSA-2048 cert (prevents Conscrypt default `KeyManager` from dropping it on `adbd` `CertificateRequest` issuer mismatch, avoiding `PEER_DID_NOT_RETURN_A_CERTIFICATE`) |
| <b>AOSP 524B Public Key</b> | 64-word LE modulus, `n0inv = -n[0]^-1 mod 2^32`, `rr = R^2 mod n`, exponent `e`, Base64-encoded inside 8192-byte `PeerInfo` (type byte `0`) |

## 5. Focus-Safe Notification, Task Launch & Build Pipeline

- <b>Focus-Safe `MessagingStyle` Pairing Notification (App Icon Avatar)</b>: Live HyperOS 4 (Android 17) testing proved two constraints: (1) launching any Activity—even translucent—pauses `WirelessDebuggingFragment` and closes the pairing port; (2) `BigTextStyle` hides HyperOS's right-side `⌄` expand chevron, whereas `MessagingStyle` keeps it. `AdbPairingReceiver` therefore keeps `Notification.MessagingStyle` + `CATEGORY_MESSAGE` + `SEMANTIC_ACTION_REPLY` + `RemoteInput` with <b>no `contentIntent`</b>, and explicitly sets `Icon.createWithResource(ctx, R.drawable.ic_launcher)` on `Person` to replace the fallback circular letter monogram (`A`).
- <b>Independent-Window Settings Deep-Link</b>: `UiKit.launchSettingsNewTask()` applies `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TOP` (plus `FLAG_ACTIVITY_LAUNCH_ADJACENT` in multi-window) so Settings runs in a separate task. The Wireless Debug button tries `android.settings.WIRELESS_DEBUGGING_SETTINGS`, falling back to `ACTION_APPLICATION_DEVELOPMENT_SETTINGS` with `:settings:fragment_args_key="toggle_adb_wireless"`, which auto-scrolls to and highlights Wireless Debugging on HyperOS 4.
- <b>Zero-Gradle CLI Pipeline</b>: `aapt2 compile/link` -> `javac --release 11` -> `d8 --min-api 29` -> `zipalign` -> `apksigner` (V2/V3), producing a `101 KB` APK.
- <b>Security</b>: `INTERNET` / `ACCESS_NETWORK_STATE` stay strictly on `127.0.0.1` loopback ADB and local mDNS by default, reaching GitHub Releases API only on manual update checks; `REQUEST_INSTALL_PACKAGES` is used solely to launch the installer for a user-initiated APK download; `android:allowBackup="false"`; `AdbPairingReceiver` and `SettingsActivity` are marked `android:exported="false"`.

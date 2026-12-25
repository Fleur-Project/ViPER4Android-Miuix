# ViPER4Android

Miuix UI for ViPER4Android FX. Full feature set of the ViPER4Android DSP engine with a modern interface.

[![Release](https://img.shields.io/github/v/release/Fleur-Project/ViPER4Android-Miuix?include_prereleases&style=flat-square)](https://github.com/Fleur-Project/ViPER4Android-Miuix/releases)
[![Telegram](https://img.shields.io/badge/Telegram-@v4amiuix-26A5E4?style=flat-square&logo=telegram&logoColor=white)](https://t.me/v4amiuix)
[![License](https://img.shields.io/github/license/Fleur-Project/ViPER4Android-Miuix?style=flat-square)](LICENSE)

## Requirements

- **Android 9.0+** (`minSdk 28`; real-time backdrop blur / Miuix Glass effects require Android 13+)
- **ViPER4Android FX driver** ([ViPERFX_RE](https://github.com/likelikeslike/ViPERFX_RE), AIDL or legacy variant)
- **Root** (`Magisk`, `KernelSU`, or `APatch`) or privileged `/system/priv-app` install for Per-App Mode

## Features

### Audio Effects

- **Dynamics**: Playback Gain Control (AGC), LUFS Targeting, Multiband Compressor (5-band), FET Compressor, Dynamic System
- **Tone**: ViPER-DDC, Spectrum Extension (VSE), FIR Equalizer (10 / 15 / 25 / 31 bands), Dynamic EQ (up to 10 bands, per-band threshold/attack/release), Convolver (IRS impulse response loading), Tube Simulator (6N1J), Psychoacoustic Bass, ViPER Bass (Natural / Pure Bass+ / Subwoofer), ViPER Bass Mono (original v0.5.0 algorithm), ViPER Clarity (Natural / OZone+ / XHiFi), AnalogX
- **Space**: Field Surround, Differential Surround, Stereo Imager (3-band width control), Headphone Surround+ (VHE), Reverberation, Auditory System Protection (Cure crossfeed)
- **Output**: Master Limiter (Output Volume / Channel Pan / Limiter), Speaker Optimization (speaker-only)

### App Features

- **Miuix Glass UI & Appearance**: Dedicated Appearance page with Light / Dark preview cards, Dynamic Monet colors, custom key colors & palette styles, squircle shapes, toggleable real-time backdrop blur, global UI scale, optional Liquid Glass bottom bar (Android 13+), adaptive navigation bar/rail, and wide two-pane layout
- **App setup wizard**: Multi-step setup for appearance, driver check & download, Global / Per-App routing verification, notification/battery/auto-start permissions, and Quick Settings tile (Android 13+)
- **In-App Driver Downloader**: Checks HAL mode (AIDL vs. legacy) and downloads the matching [ViPERFX_RE](https://github.com/likelikeslike/ViPERFX_RE) module zip directly (`Open with` Magisk/KernelSU or `Save As`)
- **Home & Quick Controls**: Master power hero card, A/B bypass toggle in the top bar, signal-path active counters, and **customizable Quick controls** (choose and drag-reorder any of the 23 toggleable effects)
- **EQ & Precision Editing**: Interactive response curve editor plus numeric stepper / direct-entry dialogs on sliders
- **Cloud Repository**: Browse, search, and filter presets, ViPER-DDC profiles, and Convolver IRS kernels by output device (`Speaker`, `Headset`, `Bluetooth`, `USB`), inspect companion `.vdc`/IRS assets, apply presets with **Download & Apply**, or batch-download selected items
- **Presets & Audio Files**: Grouped JSON v2.1 preset save/load/import/export, local `.vdc` / IRS import & deletion, live search, and fast alphabet scroller
- **Per-Device Profiles**: Automatic profile switching across Speaker, Android Auto, Wired Headphone, Bluetooth, and USB Audio
- **Per-App Filtering**: Global mode or Per-App mode with Include / Exclude app lists and show-system toggle
- **Diagnostics & Updates**: Effect descriptions on long press, Debug Log viewer with source/level filters and export (tap `Driver version` 7 times in **Settings > About**), in-app update checker (with optional RC channel), and CI, RC, and release APKs on [Telegram](https://t.me/v4amiuix)

## Installation

1. Download the latest APK from [GitHub Releases](https://github.com/Fleur-Project/ViPER4Android-Miuix/releases) or [Telegram (`@v4amiuix`)](https://t.me/v4amiuix).
2. Install the APK and open **App setup**.
3. If the DSP driver is not detected, use **Get ViPERFX driver module** in **App setup** to download the detected [ViPERFX_RE](https://github.com/likelikeslike/ViPERFX_RE) archive (AIDL or legacy) and flash it in Magisk / KernelSU / APatch.
4. Reboot your device.
5. Finish Setup (choose Global or Per-App mode) and tune your audio profiles.

> [!NOTE]
> This fork is signed with its own key. If you are switching from an APK signed by upstream,
> uninstall the existing app first. Android rejects an update signed with a different key.

## Q&A

- **What is Global Mode?**

    > Creates a single AudioEffect on session ID 0 (the global mix). The Android audio framework
    > routes all audio through session 0, so one effect instance processes everything. This is the
    > simplest and most compatible mode.

- **What is Per-App Mode?**

    > Creates a separate AudioEffect for each audio player's session ID. The DSP processes each
    > app's audio independently. Requires **either root or installation as a privileged system app**
    > (see below).

- **Why does Per-App Mode require root (or a system-app install)?**

    > On modern Android (API 34+ / Android 14+), the framework no longer broadcasts
    > `OPEN_AUDIO_EFFECT_CONTROL_SESSION`, and `AudioManager.getActivePlaybackConfigurations()`
    > returns anonymized session IDs (`sessionId:0, u/pid:-1/-1`) to ordinary apps. The app uses
    > `AudioPlaybackCallback` to detect playback state changes, then needs a privileged path to
    > recover the real session ID. Two paths are supported:
    >
    > - **Root (default):** the real session ID is read via `su -c "dumpsys audio"`.
    > - **Privileged system app (no root):** if the app is installed under `/system/priv-app`
    >   and granted the `MODIFY_AUDIO_ROUTING` permission, the framework returns the real
    >   (non-anonymized) `sessionId`/`clientUid` directly from `getActivePlaybackConfigurations()`,
    >   so no root and no `dumpsys` shell-out is needed. The app auto-detects this at runtime
    >   (the permission grant is the trigger) and prefers it over the root path.

- **How do I install as a privileged system app (per-app mode without root)?**

    > Place the APK in `/system/priv-app/ViPER4Android/` and add a privileged-permission
    > allowlist so the OS grants `MODIFY_AUDIO_ROUTING`:
    >
    > ```xml
    > <!-- /system/etc/permissions/privapp-permissions-viper4android.xml -->
    > <?xml version="1.0" encoding="utf-8"?>
    > <permissions>
    >     <privapp-permissions package="com.llsl.viper4android">
    >         <permission name="android.permission.MODIFY_AUDIO_ROUTING"/>
    >     </privapp-permissions>
    > </permissions>
    > ```
    >
    > This is done for you when the app ships inside a ROM or a Magisk module that mounts it
    > systemlessly. Without the allowlist entry the permission is silently **denied**
    > (with `ro.control_privapp_permissions=enforce`, the default), and the app falls back to the
    > root path. No platform signature is required, priv-app placement satisfies the `privileged`
    > half of the `signature|privileged` protection level.
    >
    > Note that you may need allow the following SElinux rules for the app (as system app) to work:
    >
    > ```sh
    > allow priv_app servicemanager service_manager list
    > allow priv_app viper_control_service service_manager find
    > allow priv_app default_android_service service_manager find
    > allow priv_app hal_audio_default binder { call transfer }
    > ```

- **What is Per-Device Profile?**

    > Each audio device (e.g., "Galaxy Buds Pro", "Airpods", "Speaker") keeps its own saved effect
    > settings, loaded automatically on connect and saved when the app goes to the background. See [Per-Device Profiles](#per-device-profiles) for details.

- **What is AIDL Mode / which ViPERFX_RE module should I install?**

    > Android 15+ devices commonly use the newer **AIDL** Audio Effect HAL instead of the legacy HIDL interface, while Android 14 and earlier transports stay on Legacy HAL. On Android 15+, Setup checks at runtime whether the `android.hardware.audio.effect.IFactory/default` AIDL service is registered and highlights the matching [ViPERFX_RE](https://github.com/likelikeslike/ViPERFX_RE) archive (AIDL vs. legacy) automatically.

## Presets

Presets are stored in the **v2 grouped-JSON format** (`schemaVersion: 2.1`):

> v2.1 stores the raw semantic values that send to the DSP

```json
{
  "schemaVersion": 2.1,
  "name": "My Preset",
  "equalizer": { "enable": true, "bandCount": 10, "bands": [3.0, 2.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 2.0, 3.0], "presetId": null },
  "dynamicEq": { "enable": false, "bandCount": 4, "freqs": [...], "gains": [...] },
  "ddc": { "enable": false, "device": "" }
}
```

### Migrating v1 / legacy presets to v2 and v2.1

v2 is **not** compatible with the old flat v1 JSON or the legacy ViPER4Android XML presets. Two migration paths are available:

1. **In-app export (recommended).** In the last v1 app release (1.5.5), use **Export preset as v2** to produce a `.v2.json` file, then import it in v2.
2. **Command-line tool.** For v1 JSON or legacy XML presets, use [`tools/convert_preset.py`](tools/convert_preset.py) (Python 3.11+):

    ```bash
    # v1 flat JSON  ->  v2.1
    python3 tools/convert_preset.py preset.json --to 2.1 -o preset.v2.json
    # legacy ViPER4Android XML  ->  v2.1
    python3 tools/convert_preset.py preset.xml --to 2.1 -o preset.v2.json
    # v2 -> v2.1
    python3 tools/convert_preset.py preset.v2.json -o preset.v2_1.json
    ```

The input format (v1 JSON vs. XML) and, for v1 JSON, the headphone/speaker namespace are auto-detected.
Missing fields are filled with the app defaults. Import the resulting `.v2.1.json` in the app.

> [!NOTE]
> v2 no longer stores separate headphone and speaker copies inside a preset. A preset now holds a
> single unified effect state and is applied to a device through the per-device profile system.

## Per-Device Profiles

Each audio output device keeps its **own** full effect profile. When you switch outputs, the app
automatically loads the incoming device's profile, so your speaker, wired earphones, and each pair
of Bluetooth buds or USB DACs all remember their own tuning.

### How a device is identified

The active output is detected from the Android audio routing API, and each device gets a stable `deviceId`:

- **Speaker** → `speaker`
- **Android Auto** → `android_auto`
- **Wired headphone / headset** → `wired_headphone`
- **Bluetooth** (A2DP / SCO / BLE / hearing aid) → device **MAC address** (falls back to `bt_<id>`)
- **USB DAC / headset** → `usb:product:<name>` or `usb:address:<address>` (automatically migrates legacy `usb_<id>` profiles)

Because Bluetooth and USB devices are keyed by their product/address identifiers, two different headphones or DACs
are stored separately, and reconnecting the same device restores its profile. Display names come from the device's reported product name with a route-type fallback.

### When profiles are saved and loaded

- **On output switch**: the app detects the new active device and **loads** its profile.
- **On app background** (home button, app switch / `ON_STOP`) and **on shutdown**: current settings are saved to the active device's profile.
- **First time a device is seen**: a profile is created automatically from the current settings.

### Managing profiles

Open the **Devices** tab to manage saved profiles. From a device's detail screen you can **save** the current settings to
that device, **load** its saved profile into active settings, **rename** it, or **delete** custom profiles.

## Root Access

This app may require root access for:

- **Per-App Mode**: Retrieving real audio session IDs via `dumpsys` (not needed when installed as a privileged system app, see Per-App Mode in the Q&A)
- **Debug log viewer**: Reading `logcat` for driver diagnostics

Please make sure the source of any modified APK is trustworthy to avoid any security risks.

## Contributing

Contributions are welcome. Open an issue or submit a pull request. See [Contributing Guide](CONTRIBUTING.md) for more details.

### Localization

To help with translations, follow the [template guide](app/res-template/values-template/strings.xml).

- RU: [@maurerdv](https://github.com/maurerdv)
- ZH-CN: [@Arissekai](https://github.com/Arissekai)

## Credits

- [likelikeslike/ViPER4Android](https://github.com/likelikeslike/ViPER4Android): Upstream ViPER4Android app, DSP engine integration, and feature base
- [likelikeslike/ViPERFX_RE](https://github.com/likelikeslike/ViPERFX_RE): ViPER4Android FX audio driver and AIDL/legacy HAL module
- [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix): Miuix UI, Glass, Blur, Squircle, Navigation, and Variable Symbol components
- [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass): Optional Liquid Glass bottom navigation bar and `backdrop` library (Apache 2.0)
- **Zhuhang & ViPER520**: Original ViPER4Android FX DSP creators
- **Martmists, Iscle & llsl**: Modern DSP re-implementation and ViPERFX rewrite

# Cadence

<p align="center">
  <img src="cadence-icon-1024.png" width="140" alt="Cadence Icon" />
</p>

<p align="center">
  <strong>Mindful breathing pause before distracting Android apps.</strong><br/>
  100% Free · Open Source (GPL-3.0) · Offline &amp; Zero Tracking · 1.4 MB APK
</p>

<p align="center">
  <a href="https://github.com/foxhuntedtech-lang/Cadence/releases/latest"><strong>⬇ Download Latest APK (Releases)</strong></a> ·
  <a href="https://github.com/foxhuntedtech-lang/Cadence/issues/new/choose"><strong>💬 Send Feedback / Report Bug</strong></a> ·
  <a href="https://paypal.me/able0n"><strong>❤️ Donate via PayPal</strong></a>
</p>

---

**Cadence** is a native Android application built with **Kotlin**, **Jetpack Compose**, and **OpenGL ES 2.0**. Instead of rigidly blocking your apps, Cadence introduces intentional friction—a calm, interactive 3D breathing sculpture—whenever you open distracting apps, helping you break impulsive dopamine loops.

## Features
- **Unlimited Guarded Apps:** Guard as many applications as you want with zero subscriptions or paywalls.
- **Interactive 3D Breathing Sculpture (GPU Static-VBO):** Real-time faceted frosted icosahedron surrounded by 1,326 organic clustering 3D micro-spheres that expand and float as you inhale and settle as you exhale, with hardware-adaptive LOD for low-end, mid-range, and flagship devices.
- **Architectural Bento Dashboard:** Matte carbon (`#0C0E0D`) and pale sage-mint (`#DCE7DC`) bento overview featuring hourly micro-bar waveforms, mindful stop rate, and a 7-day report.
- **Dual Access Modes:**
  1. **Timed Session:** Unlock an app for `1–30 min` and automatically re-trigger the breathing pause when time expires—even while you are still inside the app.
  2. **Free While Open:** Use the app uninterrupted while open, and re-lock automatically after exiting (with a configurable grace margin for camera/share sheets).
- **100% Offline &amp; Private:** Requests **no `INTERNET` permission** and sets `canRetrieveWindowContent="false"`—Cadence never reads screen text, messages, or passwords.
- **Automatic Localization (9 Languages):** Automatically adapts to your phone’s language across **English, Español, Português, Français, Deutsch, Italiano, 日本語, 한국어, and 简体中文** (plus Android 13+ per-app language preferences).

## Installation
1. Download `Cadence-v1.2.0.apk` from the [**Releases**](https://github.com/foxhuntedtech-lang/Cadence/releases) section and install it on your Android phone (Android 8.0 / API 26+).
2. Open **Cadence** and enable **Accessibility Service** and **Display over other apps** from the Overview setup card.
   > **Android 13 / 14 / 15 Note (“Restricted setting”):** When installing an APK outside Play Store, Android initially disables the Accessibility toggle. In Cadence’s setup card, tap **Open app info** → tap the **⋮** menu at top-right → tap **Allow restricted settings**, then return to Accessibility and enable **Cadence**.
3. Open the **Apps** tab and toggle on all the apps you want to guard.

## Build from Source
```powershell
.\gradlew.bat assembleRelease
```

## Support &amp; Feedback
- **Feedback &amp; Bug Reports:** Open an issue in [GitHub Issues](https://github.com/foxhuntedtech-lang/Cadence/issues/new/choose) (or tap **Send feedback** directly inside Cadence Settings).
- **Support Development:** If Cadence helps you reclaim your time and focus, consider supporting via [**PayPal (@able0n)**](https://paypal.me/able0n).

## License
Released under the [GNU General Public License v3.0 (GPL-3.0)](LICENSE).

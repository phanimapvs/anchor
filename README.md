<p align="center">
  <img src="docs/images/banner.svg" alt="ANCHOR: stay anchored, skip the endless scroll" width="100%">
</p>

<p align="center">
  <img alt="Android 8+" src="https://img.shields.io/badge/Android-8.0%2B-5EE29A?logo=android&logoColor=white">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white">
  <img alt="No internet" src="https://img.shields.io/badge/Internet%20permission-none-0E1412">
  <img alt="No ads" src="https://img.shields.io/badge/Ads%20%26%20tracking-zero-0E1412">
  <img alt="APK size" src="https://img.shields.io/badge/APK-~1.3%20MB-0E1412">
</p>

---

## Why ANCHOR?

Short-video feeds are built to never end. One Short turns into forty, and twenty minutes vanish.

**ANCHOR quietly steps in the moment a Reels, Shorts or Spotlight feed opens and takes you straight back out**, while the rest of the app keeps working. You can still watch normal YouTube videos, read Instagram messages or browse Snapchat chats. Only the endless feed is gone.

It runs entirely on your phone. **No internet permission, no account, no ads, no analytics.** Nothing you do ever leaves the device.

## Screenshots

<p align="center">
  <img src="docs/images/home.png" alt="Home: blocking all, with today's stats" width="260">
  &nbsp;&nbsp;
  <img src="docs/images/break.png" alt="A 15-minute break with live countdown" width="260">
  &nbsp;&nbsp;
  <img src="docs/images/apps.png" alt="Per-app switches and PIN protection" width="260">
</p>
<p align="center"><sub>Blocking all &nbsp;·&nbsp; On a break, with a live countdown &nbsp;·&nbsp; Per-app switches and PIN</sub></p>

## Features

| | |
|---|---|
| 🛡️ **Block everything by default** | Shorts, Reels and Spotlight are closed the instant they appear. Feed-only apps like TikTok or Moj are closed as soon as they open. |
| ⏸️ **Take a real break** | Pause for **10, 15 or 20 minutes**. A big countdown, a draining ring and a notification show the time left, then blocking switches back on by itself. |
| 🔐 **PIN protection** | Optional 4–6 digit PIN to pause, switch an app off or turn ANCHOR off. Wrong guesses lock it for longer each time. |
| 📊 **See your progress** | How many times ANCHOR kept you out today, which apps tried hardest, and a 7-day chart. |
| 🎛️ **Per-app control** | Turn blocking on or off for each app and for browsers separately. |
| 🌐 **Works in browsers too** | Opening a Shorts, Reels or Spotlight link in Chrome, Firefox, Brave, Edge, Samsung Internet and others gets caught as well. |
| 🪟 **No sneaky mini-player** | A Short left playing in picture-in-picture is pulled back and closed. |
| 🔒 **Private by design** | No internet permission at all, no cloud backup, no device-to-device copy of its data. |

### Apps covered

**YouTube Shorts** (incl. ReVanced) · **Instagram Reels** · **Facebook Reels** · **Snapchat Spotlight** · **TikTok** · **Moj** · **Josh** · **ShareChat** · **MX TakaTak** · **Chingari** · **any browser**

## How it works

```mermaid
flowchart LR
    A[You open an app] --> B{Short-video app<br/>or browser?}
    B -- no --> Z[ANCHOR ignores it]
    B -- yes --> C[Look at the screen layout<br/>or the address bar]
    C --> D{Shorts / Reels<br/>player showing?}
    D -- no --> Z
    D -- yes --> E{Blocking on and<br/>not on a break?}
    E -- no --> Z
    E -- yes --> F[Press Back<br/>or go Home]
    F --> G[Count it in today's stats]
```

ANCHOR uses Android's Accessibility service, listening **only** to the apps above and your browsers. What counts as a "short-video screen" lives in a small rules file, [`rules.json`](app/src/main/assets/rules.json), so when an app update changes its layout the fix is a one-line edit.

## Install

1. Get the APK from **Releases** if one is published, or build it yourself (below), then open it on your phone.
2. Open ANCHOR and follow the **Setup** card:
   - **Turn on ANCHOR in Accessibility.** On Android 13+, if it's greyed out, go to *App info › ⋮ › Allow restricted settings* first.
   - **Let it run in the background** so the phone doesn't close it.
   - **Allow notifications** for the break countdown.
3. Optionally set a PIN under **Protection**.

## Security

Reviewed against the OWASP Mobile Top 10 (2024). Highlights:

- **No network access**: the app cannot send anything anywhere.
- **PIN** stored only as a salted PBKDF2-SHA256 hash with a constant-time check. Wrong guesses are throttled, and the throttle survives closing the app.
- **Breaks run on the boot clock**, so changing the phone's time can't stretch them, and a restart ends them.
- **Tapjacking guard**: ANCHOR's screen ignores taps while another app draws over it and hides other apps' overlays on Android 12+.
- **Release builds** are signed with a private key and shrunk/obfuscated. Debug-signed releases are refused by the build.

Full notes: [`docs/BLUEPRINT.md`](docs/BLUEPRINT.md#security-020-2026-12-08).

## Build from source

Requirements: Android Studio (for its bundled JBR), Android SDK 36.

```bash
# Run the unit tests
./gradlew :app:testDebugUnitTest

# Debug build
./gradlew :app:assembleDebug

# Release build (needs your own signing key, see below)
./gradlew :app:assembleRelease
```

For release builds, create `keystore.properties` in the project root (it is git-ignored):

```properties
storeFile=keystore/anchor-release.jks
storePassword=...
keyAlias=anchor
keyPassword=...
```

### Project layout

```
app/src/main/
├── assets/rules.json          what counts as a short-video screen, per app
└── java/app/anchor/
    ├── detect/                rules model + ShortsDetector (pure Kotlin, unit-tested)
    ├── policy/                block / pause / PIN-lockout decisions (pure Kotlin, unit-tested)
    ├── security/              PIN hashing
    ├── service/               the Accessibility service and pause notification
    ├── data/                  settings and the local block log (Room)
    └── ui/                    Jetpack Compose screens
```

## Tech

Kotlin · Jetpack Compose (Material 3) · Room · kotlinx.serialization · JUnit 5 · R8

---

<p align="center"><sub>Built for one person who wanted their evenings back. All code and design are original.</sub></p>

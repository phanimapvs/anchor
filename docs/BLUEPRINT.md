# ANCHOR: blueprint (approved 2026-12-08)

Working name **ANCHOR** (rename any time). Package `app.anchor`. Personal Android app that stops endless Reels/Shorts scrolling, built from scratch. NoScroll is a feature reference only (see `research/NOSCROLL_FEATURE_MAP.md`); no code, text, assets or design copied.

## Goals
1. Reliably block or limit short-video feeds inside other apps and browsers.
2. Everything you get in NoScroll's free + premium tiers, with no ads, no paywall, no tracking, no network at all.
3. Detection that survives app updates: rules live in a JSON file you can update without a new build.
4. A premium dark UI in the same style family as VITAL (rings, cards, quick actions).

## Stack
Kotlin, Jetpack Compose (Material 3), Room, DataStore, WorkManager. One `AccessibilityService`, one foreground service. minSdk 26, target 36. Same build env as VITAL/Pagewise (JBR + Gradle 9.5.1). No internet permission.

## Feature parity (what NoScroll does)
- Blocks short videos in YouTube (incl. ReVanced/Vanced), Instagram Reels, Facebook Reels, Snapchat Spotlight, TikTok, and on Shorts/Reels/Spotlight URLs in any browser.
- Modes: **Block all**, **Allow with limits** (daily minutes, session minutes, videos per session, then a cooldown), **One and done** (scroll locked after the first video), **Pause** for 10 / 15 / 20 min with auto-resume.
- Cooldown choice: block everything, or allow leftover daily quota.
- Stats: watch time today, shorts watched, blocked, sessions, breaks, per-app split, 30-day history.
- Keep-alive: foreground notification, battery-optimisation prompt, "service was killed" alert with one-tap fix.
- Guided permission setup.

## Extra features (ours)
**Coverage**
- Indian short-video apps: Moj, Josh, ShareChat, MX TakaTak, Chingari, plus YouTube Music Shorts. (TikTok kept but it is banned in India.)
- Blocks the *Shorts/Reels tab buttons* themselves, not just the player, so you never land in the feed.
- Allow normal YouTube videos and Instagram DMs/posts while only the feed is blocked.
- Detection rules in an editable JSON (view IDs, content descriptions, URL patterns) with a built-in "detector test" screen that shows what it sees, so a broken rule after an app update is a 1-minute fix.

**Control**
- Per-app rules (e.g. YouTube limited, Instagram blocked).
- Schedules: focus hours (work/study/sleep) with stricter rules; weekends looser.
- Friction instead of a hard wall: a 10-30 s "still want to?" pause screen with breathing or a reason prompt before a session opens.
- Strict mode: changing settings or pausing needs a PIN, a typed sentence, or a waiting delay; option to lock settings during focus hours.
- Uninstall/disable protection warning (detects when the service is turned off and nags).

**Insight**
- Home dashboard: ring for today's minutes vs limit, time saved estimate, streak of days within limit.
- Weekly report, heat map of when you scroll most, top trigger apps.
- Home-screen widget and quick-settings tile (pause/resume, today's minutes).

**Privacy**
- No network, no ads, no analytics. Data stays in a local Room DB; export/delete all.

## Screens
Welcome, permission setup (accessibility, notifications, battery, Android 13+ "allow restricted settings" step for sideloaded apps), home dashboard, mode picker, per-app rules, schedule editor, friction/strict settings, stats + history, detector test, rules editor, settings (theme/accent like VITAL), the block overlay / pause screen.

## Build plan (each build installed on your phone before commit)
1. Core: service + detection for YouTube/Instagram + Block all + pause + permission setup + basic home.
2. Modes and limits: allow-with-limits, cooldown, one-and-done, per-app rules, Facebook/Snapchat/TikTok/Indian apps, browsers.
3. Stats + dashboard, history, widget and tile.
4. Schedules, friction screen, strict mode.
5. Rules JSON editor + detector test, polish, release build.

## Risks
- View IDs change when YouTube/Instagram update. Mitigation: JSON rules + text/content-description fallbacks + detector test screen.
- Android 13+ blocks accessibility for sideloaded apps until you tap "Allow restricted settings" in App info; setup screen walks you through it.
- Some phones (Xiaomi/Oppo/Vivo/Samsung) kill background services; we add the vendor-specific battery steps.
- Accessibility apps can't be on Play for this use easily; fine for personal sideloading.

## Decisions (2026-12-08)
- Name ANCHOR, package app.anchor.
- Default mode: Block all.
- Pause options: 10, 15 and 20 minutes, then auto-resume.
- Strict mode: PIN needed to pause, change mode or turn blocking off.
- Apps: cover all listed apps (the person did not narrow the list).

## Security (0.2.0, 2026-12-08)
Threat model: other apps on the phone, someone with the phone in hand, and the owner's own urge to get around the block.
- No INTERNET permission; nothing is sent anywhere. Verified on the release APK.
- Only the launcher activity and the accessibility service (system-bound, BIND_ACCESSIBILITY_SERVICE) are exported. No providers or receivers of our own.
- Pause timing uses the boot clock (elapsedRealtime), so changing the phone clock cannot stretch a break; a reboot ends a break.
- PIN: salted PBKDF2-HMAC-SHA256 (60k rounds), constant-time compare. Wrong guesses are throttled and persisted: 5 misses lock 30 s, doubling to a 15 min cap; closing the dialog or app does not reset it.
- Tapjacking: main window filters touches when obscured and hides non-system overlays (Android 12+).
- No cloud backup and no device-to-device transfer of app data (allowBackup=false + data extraction rules).
- Release builds are signed with a private key in keystore/ (git-ignored, password in keystore.properties). Releases signed with the public debug key are refused by the build.
- Rules are read only from the APK's assets; browser URL text is only matched, never acted on. Node walks are bounded.
- Known limits (Android does not allow an app to prevent these without device-admin or root): turning the service off in Accessibility settings, force-stop, clear storage (resets the PIN), uninstall.

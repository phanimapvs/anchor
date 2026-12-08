# NoScroll 1.2.10 feature map (reference only)

Source: `NoScroll_+Block+Reels+&+Shorts_1.2.10_APKPure.apk` (com.newswarajya.noswipe.reelshortblocker, versionCode 27, min SDK 23, target 34).
Decompiled with jadx 1.5.6 to `workspace/noscroll_1.2.10/jadx` on 2026-12-08.

**Rule:** this is a list of features and Android techniques only. No NoScroll code, strings, assets, layouts, names or design go into our app.

## How it works (technique)
- One `AccessibilityService` in its own process. Listens to all event types for a package allow-list, with `canRetrieveWindowContent`, `flagReportViewIds`, `flagRetrieveInteractiveWindows`, `flagIncludeNotImportantViews`, 100 ms notification timeout.
- Short-video detection = look for known view IDs in the window tree, per app:
  - YouTube / ReVanced: Shorts player underlay and reel title IDs
  - Instagram: Reels clip container ID
  - Snapchat: Spotlight view-count / profile IDs
  - TikTok: description ID; Vanced: progress ID
  - Facebook is in the allow-list (Reels)
- Browsers: every installed app that handles `ACTION_VIEW http://` is added to the allow-list at service start; URLs are matched against `youtube.com/shorts/`, `instagram.com/reels/`, `snapchat.com/spotlight/` (www, m., http/https variants).
- Block action decompiled poorly (R8 merged it into obfuscated classes). Strings show "Perform Back"; the standard way is `GLOBAL_ACTION_BACK`.
- Keep-alive: foreground "Service is running" notification, battery-optimisation exemption prompt, `KILL_BACKGROUND_PROCESSES`, a "restart accessibility service" screen and a notification when the OS kills it.
- Remote config JSON (bundled default + Retrofit fetch): promos, warning messages, premium CTA, tutorial videos.

## Modes ("plans")
| Mode | Behaviour |
|---|---|
| Block All | Every detected short is backed out of immediately. |
| Curious (beta, recommended) | Allows watching within limits: max daily watch time (min), max session duration (min), video count per session, then a cooldown / break (default 5 min). |
| Paused | Blocking paused for a chosen duration (60 min, 24 h ...), then auto-resumes ("Shorts blocking resumed"). |
| Disable Scroll | "Watch one video, then pause": scrolling disabled ~5 s after the first video. |

Cooldown options: block all shorts during cooldown, or allow using leftover daily quota during cooldown (warns it can become unlimited, min 30 s at a time).

## Tracking
- Room DB tables: `WatchHistory` (per video event: app, time, status, cooldown flag, block reason) and `PlansHistory` (mode changes / pauses).
- Event statuses: watched, blocked, session interrupted, blocked in cooldown, scroll disabled.
- Dashboard: today's estimated watch time, shorts watched, sessions, breaks, streaks broken, blocked count, per-app usage, 30-day watch-time history, average scroll metadata.
- Habit tracker (beta).

## Screens
Splash, onboarding (welcome, choose strategy, benefits carousel), accessibility permission bottom sheet with steps, home (status, current mode, pause), mode editors (daily quota, cooldown), dashboard, habit tracker, supported apps list, restart-service screen, premium purchase, purchase success, share app.

## Monetisation / tracking (we drop all of this)
AdMob banner + interstitial ads, Google Play Billing (lifetime premium; free tier limited to 3 apps; browser support and some apps premium-only), Firebase messaging + analytics, ad ID, GDPR consent (UMP), install referrer.

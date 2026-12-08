# Putting ANCHOR on Google Play

Everything Play asks for is in this folder or in the build output.

| What Play asks for | File |
|---|---|
| App bundle (.aab), version 0.3.0 (code 5) | `app/build/outputs/bundle/release/app-release.aab` |
| App icon, 512 × 512 | `docs/play/icon-512.png` |
| Feature graphic, 1024 × 500 | `docs/play/feature-graphic.png` |
| Phone screenshots (3) | `docs/play/screenshots/` |
| Accessibility declaration video | `docs/play/accessibility-disclosure.mp4` (upload to YouTube as *Unlisted*, paste the link) |
| Privacy policy URL | https://github.com/phanimapvs/anchor/blob/main/PRIVACY.md |

## Steps

1. **Developer account.** Go to https://play.google.com/console/signup, pick *Personal*, pay the one-time US$25 fee and finish identity verification. It can take a few days.
2. **Create app.** *Create app* → name `ANCHOR`, default language English, *App*, *Free*. Accept the declarations.
3. **Internal testing first.** *Test and release → Testing → Internal testing → Create new release.*
   - When asked about app signing, keep **Play App Signing** on. The key in `keystore/anchor-release.jks` becomes your *upload key*. Keep it and `keystore.properties` backed up somewhere safe: losing it means asking Google for an upload key reset.
   - Upload `app-release.aab`, release name `0.3.0`, save, then review and roll out.
   - *Testers* tab → create an email list with your own Google account → copy the opt-in link, open it on the phone, accept, then install ANCHOR from the Play Store. Uninstall the sideloaded copy first (different signing key on Play).
   - Internal testing has no review wait and no 12-tester rule. Installed this way, ANCHOR counts as a Play app, which is what GPay checks.
4. **App content** (*Policy → App content*), fill every card:
   - *Privacy policy*: the URL above.
   - *Ads*: No ads.
   - *App access*: All functionality available without special access.
   - *Content rating*: questionnaire, category *Utility / Productivity*, answer No to everything → rated Everyone.
   - *Target audience*: 18 and over (simplest; avoids the Families policy).
   - *Data safety*: **No data collected, no data shared.** Encrypted in transit: not applicable (no network). Users can't request deletion because nothing is stored off the phone.
   - *Accessibility API* (appears after upload): purpose *Other – blocks short-video feeds the user chose to block*. It is **not** an accessibility tool. Paste the description below and the unlisted YouTube link to the video.
   - *Government apps / Financial features / Health*: No.
5. **Store listing** (*Grow → Store presence → Main store listing*): paste the texts below, upload icon, feature graphic and screenshots. Category *Productivity*. Contact email: your own.
6. **Going public later.** New personal accounts must run a *closed test* with at least 12 testers opted in for 14 days in a row before *Production* unlocks. Internal testing does not count toward that. When you're ready, create a closed track with 12+ friends, wait the 14 days, then *Apply for production*.

## Listing text

**App name** (30 max)
ANCHOR: Short Video Blocker

**Short description** (80 max)
Block Reels, Shorts and Spotlight. Keep the rest of your apps. Fully offline.

**Full description**
ANCHOR stops the endless scroll without taking your apps away.

Open YouTube and the Shorts feed is gone, but search, subscriptions and normal videos still work. Same for Instagram Reels, Facebook Reels and Snapchat Spotlight, and for Reels or Shorts opened in a browser. Short-video-only apps such as TikTok, Moj, Josh, ShareChat, MX TakaTak and Chingari are blocked whole.

Need a break? Pause for 10, 15 or 20 minutes. A live countdown shows how long is left and blocking comes back by itself.

Protect yourself from your own late-night self with a PIN. It guards pausing, switching apps off and turning ANCHOR off, and it locks out after repeated wrong guesses.

See how often ANCHOR stepped in with a simple 7-day chart.

Private by design:
• No internet permission. Nothing ever leaves your phone.
• No accounts, no ads, no analytics.
• No cloud backup of your settings or history.

How it works: ANCHOR uses Android's Accessibility service only to recognise short-video screens inside the apps listed above and take you back out of them. It does not read your messages, passwords or anything you type. ANCHOR is not an accessibility tool.

## Accessibility declaration text

ANCHOR is a digital-wellbeing app that blocks short-video feeds (YouTube Shorts, Instagram and Facebook Reels, Snapchat Spotlight, and short-video-only apps) that the user chose to block. The AccessibilityService is used only to detect when one of these feeds is on screen, by checking view IDs, content descriptions and browser address-bar text in a fixed list of apps, and then to perform the Back or Home action. It never reads typed text, passwords or messages, never performs any other action, and the app has no internet permission, so no data leaves the device. Before the user is sent to Accessibility settings, an in-app disclosure explains this and asks for consent.

# ANCHOR

Personal Android app that keeps you out of Reels, Shorts and other short-video feeds. Fully offline: no internet permission, no ads, no tracking.

- Blocks YouTube Shorts (incl. ReVanced), Instagram Reels, Facebook Reels, Snapchat Spotlight, TikTok, Moj, Josh, ShareChat, MX TakaTak, Chingari, and short-video links in any browser.
- Default: block everything. Breaks of 10, 15 or 20 minutes with a live countdown, then blocking comes back by itself.
- Optional PIN to pause, switch an app off or turn ANCHOR off.

Detection rules live in `app/src/main/assets/rules.json`. Design and security notes: `docs/BLUEPRINT.md`.

## Build
Needs Android Studio's JBR and a `keystore.properties` + `keystore/` for release signing (not in git).

```
JAVA_HOME="<Android Studio>/jbr" ./gradlew :app:testDebugUnitTest :app:assembleRelease
```

# ANCHOR Privacy Policy

_Last updated: 8 December 2026_

ANCHOR is an Android app that keeps you out of short-video feeds such as YouTube Shorts, Instagram Reels and Snapchat Spotlight. This policy explains what the app does with data. In short: **nothing leaves your phone.**

## What ANCHOR collects
**Nothing is collected or shared.** ANCHOR has no internet permission, so it cannot send any data anywhere. There are no accounts, ads, analytics, crash reporters or third-party SDKs that phone home.

## Accessibility service
ANCHOR uses Android's AccessibilityService API **only to detect and leave short-video feeds**. ANCHOR is not an accessibility tool.

- **What it reads:** the on-screen layout (view identifiers and labels) and, in web browsers, the address bar, **only** while one of these apps is open: YouTube, Instagram, Facebook, Snapchat, TikTok, Moj, Josh, ShareChat, MX TakaTak, Chingari, and installed web browsers.
- **What it does:** when a short-video feed appears and blocking is on, it performs the system Back or Home action.
- **What it never does:** read other apps, read your messages, passwords or payment details, type text, or tap inside other apps.
- None of what it reads is stored or transmitted. It is examined in memory and discarded.

ANCHOR asks for your agreement on an in-app screen before you turn the service on, and you can turn it off at any time in **Settings › Accessibility**.

## Data stored on your phone
- A log of blocks: the time and which app (for example "YouTube Shorts"), used for the "Kept out today" count and 7-day chart.
- Your settings: which apps are blocked, break timing, and, if you set one, a PIN stored only as a salted PBKDF2 hash (the PIN itself is never saved).

This data stays in the app's private storage. It is excluded from cloud backup and device-to-device transfer, and is deleted when you uninstall the app or clear its storage.

## Permissions
- **Accessibility service:** blocking, as described above.
- **Notifications:** shows the countdown during a break.
- **Hide overlay windows:** stops other apps from drawing over ANCHOR's screens (tapjacking protection).
- **Package visibility (specific apps and browsers):** to know which apps to watch and to bring a picture-in-picture Short back so it can be closed.

## Children
ANCHOR does not knowingly collect any data from anyone, including children.

## Changes
Changes to this policy will be published at this address with a new "Last updated" date.

## Contact
Questions: open an issue at https://github.com/phanimapvs/anchor/issues

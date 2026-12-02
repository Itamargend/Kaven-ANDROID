# Kaven — A/B Polls Prototype (Android)

> **Unofficial prototype.** Kaven is an independent design showcase built on Telegram for Android 13.2.2 to demonstrate **A/B polls for channels**. It is not affiliated with Telegram, uses its own app name (**Kaven**) and icon, and keeps Telegram's GPL license intact.

## What this prototype adds

- **Composer (`A/B Test` switch):** Inside a channel's New Poll screen, switch on **A/B Test** and pick **Wording**, **Picture**, or **Video** at the top of the sheet. Add Version A and Version B back-to-back (plus an optional **Neutral** baseline in Picture or Video mode), add follow-up questions with **+ Add question** (up to 10, revealed one at a time as readers vote), and tap **Preview A/B test** to test every version before posting. Results stay hidden until close (24 hours by default) and channel polls stay anonymous.
- **Reader experience:** Each reader sees only their assigned version, labeled **A/B test poll**. Picture tests stay blurred under Telegram's spoiler until tapped; video tests require watching the clip to the end in full screen before voting unlocks.
- **Owner Results & Export (`A/B Results`):** Channel owners and admins see **A/B Results** under every A/B test poll and in its context menu. The results screen shows a **Compare** tab (winner hero card with creative thumbnails, Absolute/Relative delta toggle, 95% confidence Forest Plot, 3-tile KPI strip, tappable legend chips, answer bars with CI whiskers, against-neutral lift bars, scrubbable 24-hour area-line chart, and country/language breakdowns), per-version tabs (including revealed/watched-before-voting totals), and **CSV**, **Excel (`.xlsx`)**, and **PNG** exports.
- **Dark mode & Hebrew RTL:** Both light/dark themes and English/Hebrew (RTL) are supported across all new screens and controls.

## How the prototype fakes the server side

Telegram's servers are unchanged, so version splitting and large-scale demo results run on the device:

1. **Client-side split:** Each version (and follow-up question) posts as a regular Telegram poll linked by an 8-byte ASCII tag in the answer option IDs. This app assigns each account deterministically via `SHA-256(userId + ":" + groupId) % versionCount` and hides the other versions. Stock Telegram clients show every version and unblurred pictures.
2. **Real votes + seeded demo totals:** Votes cast in the channel are real and counted per version by Telegram, and local reveal/watch/vote events are logged on the device. To demonstrate the owner Results screen and exports at realistic channel scale, the large demo totals, confidence intervals, 24-hour curves, country/language breakdowns, and exported rows layer real votes/events onto a deterministic seeded dataset that produces identical numbers on both Android and iOS.

## Building with your own API keys

No Telegram API keys are stored in this repository. To build:

1. Obtain your own `api_id` and `api_hash` at [my.telegram.org](https://my.telegram.org).
2. Create a gitignored `local.properties` file in the repository root with:
   ```properties
   TELEGRAM_API_ID=your_api_id
   TELEGRAM_API_HASH=your_api_hash
   ```
3. Build with Android Studio 2025.1.4 / JDK 21, Android SDK 36, and NDK 27.2.12479018:
   ```sh
   ./gradlew :TMessagesProj_App:assembleAfatDebug
   ```
4. To test safely against Telegram's test servers, tick **Test Backend** on the debug build's login screen and use a test-server account.

For the architecture map and cross-platform notes, see `KAVEN.md`, `KAVEN-PLAN.md`, and `KAVEN-POLL-MAP.md`.

---

## Telegram messenger for Android

[Telegram](https://telegram.org) is a messaging app with a focus on speed and security. It’s superfast, simple and free.
This repo contains the official source code for [Telegram App for Android](https://play.google.com/store/apps/details?id=org.telegram.messenger).

## Creating your Telegram Application

We welcome all developers to use our API and source code to create applications on our platform.
There are several things we require from **all developers** for the moment.

1. [**Obtain your own api_id**](https://core.telegram.org/api/obtaining_api_id) for your application.
2. Please **do not** use the name Telegram for your app — or make sure your users understand that it is unofficial.
3. Kindly **do not** use our standard logo (white paper plane in a blue circle) as your app's logo.
3. Please study our [**security guidelines**](https://core.telegram.org/mtproto/security_guidelines) and take good care of your users' data and privacy.
4. Please remember to publish **your** code too in order to comply with the licences.

### API, Protocol documentation

Telegram API manuals: https://core.telegram.org/api

MTproto protocol manuals: https://core.telegram.org/mtproto

### Compilation Guide

**Note**: In order to support [reproducible builds](https://core.telegram.org/reproducible-builds), this repo contains dummy release.keystore,  google-services.json and filled variables inside BuildVars.java. Before publishing your own APKs please make sure to replace all these files with your own.

You will require Android Studio 2025.1.4, Android NDK 27.2.12479018 and Android SDK 36.

1. Clone the Telegram source code with its submodules:
   ```bash
   git clone --recursive --shallow-submodules https://github.com/DrKLO/Telegram.git Telegram
   ```
   In case you forgot the `--recursive` flag, change to the `Telegram` directory and run:
   ```bash
   git submodule init && git submodule update --init --recursive --depth=1
   ```
2. Copy your release.keystore into TMessagesProj/config
3. Fill out RELEASE_KEY_PASSWORD, RELEASE_KEY_ALIAS, RELEASE_STORE_PASSWORD in gradle.properties to access your  release.keystore
4.  Go to https://console.firebase.google.com/, create two android apps with application IDs org.telegram.messenger and org.telegram.messenger.beta, turn on firebase messaging and download google-services.json, which should be copied to the same folder as TMessagesProj.
5. Open the project in the Studio (note that it should be opened, NOT imported).
6. Fill out values in TMessagesProj/src/main/java/org/telegram/messenger/BuildVars.java – there’s a link for each of the variables showing where and which data to obtain.
7. You are ready to compile Telegram.

### Localization

We moved all translations to https://translations.telegram.org/en/android/. Please use it.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="branding/kaven-header-dark.svg">
  <img alt="Kaven — Native A/B Polls for Telegram Channels" src="branding/kaven-header-light.svg" height="68">
</picture>

# A/B Polls for Telegram Channels — Android (Kaven Prototype)

Turn any Telegram channel poll into a native A/B test across wording, pictures, or videos. Each subscriber sees only one assigned version — with spoiler-blur reveal and watch-to-end playback locks — while channel owners view private A/B results with 95% confidence intervals and export to CSV, Excel, or PNG.

> **Unofficial prototype.** Kaven is an independent design and engineering showcase built on **Telegram for Android 13.2.2** (`DrKLO/Telegram@21f7d10`). It is not affiliated with Telegram, uses its own app name (**Kaven**) and icon, and preserves Telegram's GPLv2 license.

![A/B Polls for Channels — Create, Split Readers, and Owner A/B Results](Media/preview.jpg)

**Related repositories:**
- **Unified submission hub & `git apply` patches:** [`Itamargend/kaven-ab-polls`](https://github.com/Itamargend/kaven-ab-polls) (`ios/` + `android/` patches, `Media/demo.mp4`, and MTProto proposal)
- **Full Android diff:** [`main...ab-polls`](https://github.com/Itamargend/Kaven-ANDROID/compare/main...ab-polls) (`19` feature files, `+6,279 / -38` lines)
- **iOS parity build:** [`Itamargend/Kaven-IOS`](https://github.com/Itamargend/Kaven-IOS/tree/ab-polls) (Telegram for iOS 13.2)

---

## Why Native A/B Polls Are a Revenue Engine Waiting Inside Telegram

Telegram Channels are no longer broadcast lists — they are full-scale media businesses, product communities, newsrooms, and creator storefronts reaching hundreds of millions of readers every day. Yet channel owners still make their highest-leverage creative decisions by gut feel.

When a publisher wants to test two headlines, a creator wants to pick between two cover posters, or a brand wants to validate two product teasers before going to press, Telegram gives them two broken choices: post both publicly (polluting the feed and introducing order bias) or link out to an external survey tool (losing ~90% of readers the moment they leave the chat).

Native A/B Polls close that loop right where the audience already reads — and unlock a rare **dual-sided revenue engine** built entirely on monetization rails Telegram already owns:

1. **Telegram Stars (Pay-per-test and scale tiers):** Channel owners spend Stars to run larger audience splits, extended test durations, or multi-question research funnels. Audience insight becomes immediate, recurring Stars demand from the exact segment with the highest willingness to pay: commercial channels and creators.
2. **Channel Boosts (Level-gated power tools):** Unlocking Neutral baseline controls, geographic and language breakdowns, and one-tap CSV / Excel / PNG exports at higher Channel Boost tiers gives channel owners a concrete commercial reason to drive Premium boosts from their audience.
3. **Telegram Business & Telegram Ads (Higher platform-wide CTR):** Before putting paid budget behind a Telegram Ad or sponsored post, businesses can A/B test two creatives organically inside their own channel with blurred or watch-to-end validation, ship only the statistically proven winner, and lift click-through rates — directly increasing advertiser ROI, retention, and Telegram Ads revenue.

### Why this must be native — never a bot or Mini App

Third-party bots and Mini Apps cannot enforce a native spoiler-blur tap-to-reveal lock inside the channel bubble, cannot gate voting behind full-screen watch-to-end video playback, cannot silently assign each subscriber to a single feed message without cluttering the timeline, and immediately break the zero-friction trust of a standard Telegram poll. Only first-party client and server support makes a 50/50 split feel as effortless as tapping an ordinary poll.

---

## How It Works

### 1. Composer (`A/B Test`)
- Inside a channel's **New Poll** sheet, switch on **A/B Test** (`Split readers across versions`).
- Pick **Wording**, **Picture**, or **Video** from the top segmented control.
- Enter **Version A (control)** and **Version B (variant)** back-to-back, plus an optional **Neutral** baseline in Picture or Video mode.
- Add sequential follow-up questions with **+ Add question** (up to 10; readers unlock each next question only after voting on the previous one).
- Tap **Preview A/B test** before posting to inspect every version and simulate reveal/watch locks.
- Results stay hidden until close (24 hours by default) and channel polls remain anonymous.

### 2. Reader Experience & Media Locks
- Each reader sees only their assigned version, subtly labeled **A/B test** in the poll bubble and chat list preview.
- **Picture tests** arrive under Telegram's native spoiler dust blur (`Tap to reveal`). Voting stays locked until the reader reveals the image.
- **Video tests** show a `Watch to vote` lock and require watching the clip to the end in `PhotoViewer` before voting unlocks.
- Votes stay isolated per version so Version A and Version B never leak into each other.

### 3. Owner-Only `A/B Results` & Export
- Channel owners and admins see **A/B Results** directly under the poll bubble and in the message context menu.
- **Compare tab:** Clear-winner hero card with side-by-side creative thumbnails, animated `pts` / `%` lift toggle, 95% confidence Forest Plot, 3-tile KPI strip (`Total votes`, `Split`, `Revealed` / `Watched`), tappable version chips, answer distribution bars with 95% CI whiskers, lift-against-neutral bars (when Neutral is attached), scrubbable 24-hour area-line chart, and country/language splits.
- **Per-version tabs (`Version A`, `Version B`, `Neutral`):** Per-variant voter counts, reveal/watch completion rates, and option breakdowns.
- **One-tap export:** **CSV (`.csv`)**, **Excel (`.xlsx`)**, and shareable **Results image (`.png`)**.
- **Full parity:** Identical behavior, design, Light/Dark themes, and **English + Hebrew (RTL)** localization across Android and iOS.

---

## Architecture & Upstream Footprint

Pure A/B Polls feature diff against `DrKLO/Telegram@21f7d10`: **19 files changed (`+6,279 / -38` lines)**.

### New Feature Modules (7 files)
| File | Responsibility |
| :--- | :--- |
| `TMessagesProj/src/main/java/org/telegram/messenger/kaven/KavenAbTag.java` | 8-byte ASCII option-ID tag encoder/decoder |
| `TMessagesProj/src/main/java/org/telegram/messenger/kaven/KavenAbPolls.java` | Deterministic SHA-256 split, group visibility filter, reveal/watch locks, multi-question sequencing, local telemetry |
| `TMessagesProj/src/main/java/org/telegram/messenger/kaven/KavenAbResults.java` | Wilson & Wald 95% CI statistics, deterministic seeded channel-scale aggregator layered over real votes, CSV / XLSX / PNG exporters |
| `TMessagesProj/src/main/java/org/telegram/messenger/kaven/KavenAbHebrew.java` | Bundled Hebrew (RTL) lookup helper for in-app Hebrew language switching |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/poll/KavenPollPreviewSheet.java` | Pre-post interactive preview sheet for A / B / Neutral versions and follow-up questions |
| `TMessagesProj/src/main/java/org/telegram/ui/Components/poll/KavenResultsActivity.java` | Native Android `A/B Results` fragment (hero card, Forest Plot, `pts`/`%` toggle, CI bars, 24h area chart, regions, export sheet) |
| `TMessagesProj/src/main/res/values-iw/strings.xml` | Hebrew (RTL) localization resources |

### Upstream Integration Hooks (12 files)
| Area | Touched Upstream Files |
| :--- | :--- |
| **Poll Composer & Sending** | `ChatAttachAlertPollLayout.java`, `SendMessagesHelper.java` |
| **Timeline Filtering & Deletion** | `ChatActivity.java`, `MessagesController.java`, `NotificationCenter.java`, `DialogCell.java` |
| **Poll Bubble, Media Spoiler & Video Lock** | `ChatMessagePoll.java`, `PollContentDrawable.java`, `ChatMessageCell.java`, `PhotoViewer.java` |
| **Localization & Strings** | `LocaleController.java`, `res/values/strings.xml` |

---

## Proposed Production MTProto TL Schema

In production, Telegram's servers would assign buckets, enforce reveal/watch gates, and return private owner metrics directly instead of posting parallel polls:

```tl
poll#... flags:# id:long closed:flags.0?true public_voters:flags.1?true
    multiple_choice:flags.2?true quiz:flags.3?true
    ab_require_view:flags.7?true
    question:TextWithEntities answers:Vector<PollAnswer>
    close_period:flags.4?int close_date:flags.5?int
    ab_group_id:flags.6?long ab_version:flags.6?int ab_version_count:flags.6?int = Poll;

pollAbMetrics#... version:int voters:int impressions:int revealed_or_watched:int
    results:Vector<PollAnswerVoters> = PollAbMetrics;

messages.pollAbResults#... flags:# ab_group_id:long variants:Vector<PollAbMetrics>
    min_confidence:double = messages.PollAbResults;

messages.getPollAbResults#... peer:InputPeer ab_group_id:long = messages.PollAbResults;
```

### Prototype Scope & Known Limits
Because this prototype runs directly against unmodified Telegram test servers:
1. **Client-side split:** Each version (and follow-up question) posts as a standard Telegram poll linked by an 8-byte ASCII tag in the answer option IDs. The client computes `SHA-256(userId + ":" + groupId) % versionCount` and hides non-assigned versions. Unmodified stock Telegram clients display every posted version and unblurred pictures.
2. **Real votes + deterministic demo scale:** Every vote cast in the channel is real and stored by Telegram's servers per version, and reveal/watch events are logged locally. To demonstrate `A/B Results` and exports at realistic channel scale (~10K votes, 95% CI Forest Plot, 24-hour curves, and geo/language splits), real votes and local events layer onto a deterministic seeded dataset that produces identical numbers on both Android and iOS.

---

## Building & Testing

No Telegram API keys are committed to this repository.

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
4. **Test servers:** Tick **Test Backend** on the debug build's login screen and sign in with a Telegram test-server account.
5. **Testing Reader A / Reader B on one device (debug builds):** Place a single-line file `kaven_demo_reader.txt` containing `A` or `B` in the app's files directory (`files/kaven_demo_reader.txt`) and relaunch to preview the subscriber split without a second phone number; delete the file to return to Owner mode.

For full cross-platform implementation maps and design notes, see [`KAVEN.md`](KAVEN.md), [`KAVEN-PLAN.md`](KAVEN-PLAN.md), and [`KAVEN-POLL-MAP.md`](KAVEN-POLL-MAP.md).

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

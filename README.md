<p align="center">
  <img src="assets/readme/hero.webp" alt="Stay Clean: a quiet guard for Android that holds the door when willpower will not" width="100%">
</p>

<p align="center">
  <a href="https://github.com/abhilashongit/StayClean/releases/latest"><img alt="Download APK" src="https://img.shields.io/badge/Download-APK-E8A15A?style=for-the-badge&logo=android&logoColor=08090A"></a>
  &nbsp;
  <a href="docs/INSTALL.md"><img alt="Install guide" src="https://img.shields.io/badge/Install-guide-1F2023?style=for-the-badge"></a>
  &nbsp;
  <a href="https://stayclean-site.vercel.app"><img alt="Website" src="https://img.shields.io/badge/Visit-website-1F2023?style=for-the-badge"></a>
</p>

<p align="center">
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-08090A">
  <img alt="Version 1.9.6" src="https://img.shields.io/badge/version-1.9.6-08090A">
  <img alt="Build" src="https://github.com/abhilashongit/StayClean/actions/workflows/build.yml/badge.svg">
  <img alt="License MIT" src="https://img.shields.io/badge/license-MIT-08090A">
  <img alt="No tracking" src="https://img.shields.io/badge/tracking-none-08090A">
</p>

## Why it exists

You already know you should not be ordering at 1 am, or scrolling at two, or opening that tab at all. Knowing was never in short supply. What runs out, late at night, is the small gap between the urge and the act, and most "digital wellbeing" tools fill that gap with a polite reminder carrying a button to ignore it.

Stay Clean is built for that gap. It closes what you asked it to close, keeps it closed, and then gives you something to do with the next ten seconds.

No lectures, no ads, no account. Just a door which holds.

## What it holds

| | Guard | What happens |
|---|---|---|
| 🍜 | **Food curfew** | Swiggy and Zomato close the moment they open, 12 am to 5 am IST. |
| 🧾 | **Weekly order limit** | 3 orders a week to start (set 1 to 8). The next one needs a specific written reason, and after it checkout stays covered until Monday. Browsing stays open. Lowering the limit applies at once; raising it waits for next Monday. |
| 🌙 | **Night lock** | Instagram and X are held from 11 pm to 5 am, in the apps and on the websites. Once on for the night, it stays on. |
| ⏱️ | **Instagram and X time** | Each gets its own allowance in every 30 minutes, 5 minutes to start (0 to 7 min 30 sec). App and website share it. |
| 🚫 | **Adult-site filter** | Shuts the tab, Incognito included, then leaves the browser. |
| 🧭 | **Reddit, kept useful** | Adult communities and adult searches close. Ordinary communities and your feed are left alone. |
| 🏦 | **Bank Pass** | Banks and UPI apps distrust accessibility services, so the guard steps off for them and asks to be let back in the moment you leave. |
| 🌅 | **Gentle edges** | Wind-down reminders at 10:50 and 10:55 pm, 5 emergency minutes a night for Instagram and X, and a warm glow on your first morning unlock. |
| 🔒 | **Hard to undo on a whim** | Uninstall needs Device Admin removed first, and this app's own settings pages stay shut from 11 pm to 6 am. |

## Slide to rise

<p align="center">
  <img src="assets/readme/rise.webp" alt="Three screens: a line above the slider, the slider pushed halfway, and the kinder line with gold light and a Done button" width="100%">
</p>

A black screen ends the act. It does not do much for the person holding the phone.

So every block now lands on one line and one slider. The knob is heavy on purpose: it trails your thumb, the haptics grow as you push, and then it gives way all at once. Gold light brushes up both edges of the screen, the line turns into a kinder one, and it stays there until you are ready.

The lines come in pairs, one to push with and one for afterwards. A ringing call or a locked screen clears the whole thing at once, because a wellbeing app has no business standing between you and your phone.

## How the blocking works

<p align="center">
  <img src="assets/readme/layers.webp" alt="Four stages: notice, decide, close and rise, with a cover for when the guard is switched off" width="100%">
</p>

A blocker is only as good as its weakest way round. Each row below is a way round we have thought about, and what the app does with it.

| The way round | The answer |
|---|---|
| Change the phone's clock | Two clocks are read: the phone's, and a network-anchored one that runs on time since boot. If either says "night", it is night. |
| Use Incognito | The guard works the browser's own controls, so it never needs your history. |
| Find a site no list knows | Host-name rules, explicit search words, age-gate wording and tube-site menus back up the list. |
| Use the website instead of the app | instagram.com, x.com and twitter.com are held and timed like the apps. |
| Force the app open again and again | A single-flight gate runs one block at a time, so spamming it wins nothing. |
| Switch the guard off | Browsers and guarded apps are covered at once, everything else after one minute. Calls, messages, banks and Settings stay reachable. |
| Restart the phone to reset that minute | A restart counts as the minute being over. |
| Order just one more | The count is kept per week, on network time when it is available. |

**The adult filter, briefly.** The app carries 833,373 domains and 28,228 adult Reddit communities as compressed SHA-256 fingerprints, so no readable list of names ships inside it. An unlisted address has roughly a one-in-a-million chance of colliding with a listed one. Short, ambiguous words count only when they stand alone, which is why *Essex* and *analysis* go about their day.

**Closing a tab.** Browsers change, so the closer does not trust a single method. It tries the tab button, then the menu, then the tab grid, then Back, checking after each step whether the page is gone. Home is the last resort.

## One day

<p align="center">
  <img src="assets/readme/day.webp" alt="A 24-hour chart of every rule in India Standard Time" width="100%">
</p>

## How it is tested

<p align="center">
  <img src="assets/readme/proof.webp" alt="Four release gates: 118 logic tests, automatic build, virtual phone walk-through and a published checksum" width="100%">
</p>

The rules that decide *whether* to block are plain Java with no Android attached: clock phases, the order count, the lockdown cover, address matching, Reddit screens, even the weight of the slider. That is what lets **118 tests** run in seconds, no phone required.

```bash
./gradlew test
```

Tests cannot feel a screen, so a release is also installed on a virtual Android phone (API 30) with stand-in food, browser and bank apps. For 1.9.6 that walk covered an adult page, a push and let-go, a full slide, the weekly checkout, the 1 am food lock, instagram.com at night, an incoming call and screen-off.

What this does **not** cover: the real Swiggy, Zomato and bank apps, every manufacturer's battery manager, or how the haptics feel in your hand. The virtual walk is run by hand, not by CI.

## Built to last

A blocker is a long-term promise, and long-term promises break under weight. So the app is kept light.

| Choice | Why it matters later |
|---|---|
| No third-party libraries in the app | Nothing upstream can change, break or start collecting. JUnit is used for tests only. |
| No server, no accounts | Nothing to host, pay for, leak or switch off. |
| About 6,000 lines of Java, 2.5 MB APK | Small enough for one person to read in an evening or two. |
| Decisions separated from Android code | A rule can be changed and proven without a phone. |
| Failures lean safe | A damaged list still leaves the name rules working; if the screen cannot be drawn, the app is still closed. |
| Lists rebuilt by script | `tools/` regenerates them, and the Reddit packer refuses to write if an ordinary community would match. |
| Event-led, polling only when needed | It looks closely while a watched app is in front, and waits otherwise. |

## Your privacy

- **No analytics, ads, accounts or cloud.** Everything stays on the phone.
- The one network call is a tiny `HEAD` request to Google or Cloudflare, to read the real time.
- The Accessibility service reads what is on screen where it guards: app names, browser addresses and pages, Reddit headers, and Swiggy or Zomato screens, pay taps and order notifications to count orders. None of it is sent anywhere.

Details in **[docs/PRIVACY.md](docs/PRIVACY.md)**.

## Honest limits

Stay Clean is a speed bump for a weak moment, not a prison. Safe Mode, `adb uninstall` or a factory reset will beat it. A redesign of Swiggy or Zomato can make the order count miss. In-app browsers and other food apps are not watched. The adult filter will still miss some sites and, rarely, flag a harmless one.

More in **[docs/HOW_IT_WORKS.md](docs/HOW_IT_WORKS.md#known-limits)**. If something feels stuck, see **[docs/TROUBLESHOOTING.md](docs/TROUBLESHOOTING.md)**.

## Install in two minutes

1. Open the **[latest release](https://github.com/abhilashongit/StayClean/releases/latest)** on your phone and download **`stay-clean-v1.9.6.apk`**. Updating? Install over the top; your settings stay. (On v1.4 or older, update between 6 am and 11 pm IST.)
2. Open the file, and allow your browser to *install unknown apps* if asked.
3. If Play Protect warns you, tap **More details → Install anyway** ([why it warns](docs/INSTALL.md#why-play-protect-warns)).
4. Open **Stay Clean** and finish the six protection switches from top to bottom, **Guard** last.
5. Guard greyed out? Go to **Settings → Apps → Stay Clean → ⋮ → Allow restricted settings**.

To check the file first, compare its SHA-256 with [`dist/SHA256SUMS.txt`](dist/SHA256SUMS.txt).

## Build it yourself

```bash
git clone https://github.com/abhilashongit/StayClean.git
cd StayClean
./gradlew test assembleDebug        # JDK 17+ and the Android SDK
```

Signed releases are explained in **[docs/BUILDING.md](docs/BUILDING.md)**.

```
StayClean/
├── app/          Android app (Java) and its tests
├── tools/        scripts that build the filter lists
├── docs/         install, how it works, privacy, building, troubleshooting
├── site/         the website
├── assets/       images used here
├── dist/         release checksums
└── licenses/     font and list licences
```

Pull requests are welcome, especially new lines for the slider and notes on other browsers. See **[CONTRIBUTING.md](CONTRIBUTING.md)**.

Code is **[MIT](LICENSE)**. The typeface is **Inter** by Rasmus Andersson ([OFL 1.1](licenses/Inter-OFL.txt)). The adult fingerprints come from [public lists](licenses/adult-lists.txt). Stay Clean is independent and **not affiliated with or endorsed by** Swiggy, Zomato, Instagram, X, Reddit, Google or Meta.

---

## Make tonight the easy one

Stay Clean will not decide for you. It holds the door long enough for you to decide well.

<p align="center">
  <img src="assets/readme/slide.svg" alt="The Slide to rise control, sliding across and turning gold" width="640">
</p>

<p align="center">
  <a href="https://github.com/abhilashongit/StayClean/releases/latest"><b>Download the latest APK</b></a> · <sub>Be kind to yourself. 🤍</sub>
</p>

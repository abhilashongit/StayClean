<p align="center">
  <img src="assets/banner.png" alt="Stay Clean: a quiet guard for late nights" width="100%">
</p>

<p align="center">
  <a href="https://github.com/abhilashongit/StayClean/releases/latest"><img alt="Download APK" src="https://img.shields.io/badge/Download-APK-000000?style=for-the-badge&logo=android&logoColor=white"></a>
  &nbsp;
  <a href="docs/INSTALL.md"><img alt="Install guide" src="https://img.shields.io/badge/Install-guide-1a1a1a?style=for-the-badge"></a>
</p>

<p align="center">
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-000?logo=android&logoColor=white">
  <img alt="Version 1.9.6" src="https://img.shields.io/badge/version-1.9.6-000">
  <a href="https://github.com/abhilashongit/StayClean/releases"><img alt="Downloads" src="https://img.shields.io/github/downloads/abhilashongit/StayClean/total?label=downloads&color=000&labelColor=000"></a>
  <img alt="License MIT" src="https://img.shields.io/badge/license-MIT-000">
  <img alt="No tracking" src="https://img.shields.io/badge/tracking-none-000">
  <img alt="Build" src="https://github.com/abhilashongit/StayClean/actions/workflows/build.yml/badge.svg">
</p>

---

## Hello 👋

**Stay Clean** is a small, calm Android app for the hours when willpower is lowest. It shuts a few doors at night and keeps them shut, without lectures, ads or accounts.

When something gets stopped, the app is closed at once and one line waits above a slider: **Slide to rise**. Push through its weight, gold light brushes up the edges of the screen, and the line turns into a kinder one that stays.

<p align="center"><img src="assets/screens.png" alt="Block screen, app home and silent tab close (illustrations)" width="92%"></p>
<p align="center"><sub>Illustrations of the three moments, drawn from the app's real wording. Your phone may look slightly different.</sub></p>

## What it does

| | Feature | How it behaves |
|---|---|---|
| 🍜 | **Food-app curfew** | Swiggy and Zomato close the moment they open, **12:00 am to 5:00 am IST**. |
| 🧾 | **Weekly order limit** | **3 food orders a week** to start, set anywhere from 1 to 8. The next one asks for a written reason, and after that checkout stays covered until Monday. Browsing the app stays open. Lowering the limit applies at once; raising it starts next Monday. |
| 🌙 | **Night lock** (toggle) | Instagram and X are held shut **11 pm to 5 am**, in the apps and on instagram.com, x.com and twitter.com in browsers. Once it is on at night, it stays on until morning. |
| ⏱️ | **Instagram and X limits** | Each gets its own allowance in every 30 minutes, **5 minutes** to start. Set it anywhere from **0 to 7 min 30 sec** on a wheel; changeable once a day, and raising it opens from 6 am. Time on instagram.com and x.com counts toward the same allowance as the app. Past the limit, you see *"Back in N min."* |
| 🌅 | **Morning glow** | The first unlock after 6 am (before noon) brings a soft warm glow over the bottom of the screen for a few seconds. Once a day. |
| 🚫 | **Adult-site filter** | Closes the tab quietly (Incognito included), then leaves the browser. Checks a bundled list of over 800,000 domains, explicit searches, and age-gate or tube-site pages no list knows. Any app that opens web links counts as a browser. |
| 🧭 | **Reddit, kept useful** | Adult communities close the moment they open, in the Reddit app or a browser. Ordinary communities, spoiler posts, profiles and your feed are left alone. In the app it steps back instead of closing Reddit. |
| 🔎 | **Reddit search and Saved** | Searching adult words closes the search, in the Reddit app and in browsers. Saved pages on reddit.com close in browsers. |
| 🏦 | **Bank Pass** | Banks and UPI apps flag any accessibility service as a risk. When one opens, Stay Clean switches itself off so the app works; when you leave, **browsers and guarded apps are covered at once**, and after **one minute** so is everything else except calls, messages, banks and Settings, until it is back on. One tap brings it back. The same happens if the guard is switched off any other way. On by default; needs *Cover screen* and *Usage access*. Covers SuperMoney, Axis ONEApp and the common bank/UPI apps automatically. |
| 🌙 | **Wind-down and emergency access** | Gentle reminders at 10:50 and 10:55 pm to wrap up on Instagram and X. During quiet hours, 5 emergency minutes for the whole night, shared by both, started on purpose in Stay Clean and counted only while open. |
| 🔋 | **Easy on battery** | Sleeps through the day, wakes before the night window. |
| 🔒 | **Hard to undo on a whim** | Uninstall needs Device Admin removed first. This app's settings pages stay shut from 11 pm to 6 am. |

The lines come in pairs, one to push with and one for afterwards, drawn from a shuffled bag so none repeats until the rest have had a turn. A ringing call or the screen going off takes the slider away at once.

## A day in IST

<p align="center"><img src="assets/timeline.png" alt="24-hour timeline of every rule" width="100%"></p>

Times are fixed to **India Standard Time (UTC+5:30)**. Stay Clean also checks a network-time anchor, and when the phone clock and trusted time disagree, the stricter answer wins. Changing the system clock does not buy you a loophole.

## Install on Android (2 minutes)

1. On your phone, open the **[latest release](https://github.com/abhilashongit/StayClean/releases/latest)** and download **`stay-clean-v1.9.6.apk`**. Already on an older version? Install it over the top. Your settings stay, and updates are never blocked (on v1.4 or older, update between 6 am and 11 pm IST).
2. Open the file. If Android asks, allow your browser to *install unknown apps*.
3. If **Play Protect** warns you, tap **More details → Install anyway**. This is normal for apps outside the Play Store that use Accessibility ([why](docs/INSTALL.md#why-play-protect-warns)).
4. Open **Stay Clean** and finish the six **PROTECTION** switches, top to bottom. Do **Guard** last.
5. If Guard is greyed out: **Settings → Apps → Stay Clean → ⋮ → Allow restricted settings**, then try again.

Full walk-through with screenshots-in-words and fixes: **[docs/INSTALL.md](docs/INSTALL.md)**.

Want to verify the file first? Compare its checksum with `dist/SHA256SUMS.txt`:

```bash
sha256sum -c dist/SHA256SUMS.txt
```

## Your privacy

- **No analytics, no ads, no accounts, no cloud.** Everything stays on the phone.
- The only network call is a tiny `HEAD` request to Google or Cloudflare to read the `Date` header, so the app can tell real time from a tampered clock.
- The Accessibility service reads what is on screen in the places it guards: the app name, browser address bars and pages, Reddit headers, and Swiggy or Zomato screens to count orders. Nothing it reads is sent anywhere.

Details: **[docs/PRIVACY.md](docs/PRIVACY.md)**.

## Honest limits

Stay Clean is a speed bump built for a moment of weakness, not a prison. A determined you can still win: Safe Mode, `adb uninstall`, or a factory reset. Order counting reads the words on Swiggy and Zomato screens, so a redesign of those apps can make it miss. The adult filter can still miss a site or, rarely, catch an innocent one. More in **[docs/HOW_IT_WORKS.md](docs/HOW_IT_WORKS.md#known-limits)**.

If something feels stuck, see **[docs/TROUBLESHOOTING.md](docs/TROUBLESHOOTING.md)**.

## Build it yourself

```bash
git clone https://github.com/abhilashongit/StayClean.git
cd StayClean
./gradlew test assembleDebug        # needs JDK 17+ and the Android SDK
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`. Signed release builds are explained in **[docs/BUILDING.md](docs/BUILDING.md)**.

## Repository map

```
StayClean/
├── app/                      Android app (Java, no AndroidX)
│   └── src/
│       ├── main/java/com/stayclean/   guard logic, overlay, services
│       ├── main/res/                  Inter font, icon, accessibility config
│       └── test/java/com/stayclean/   115 JVM tests
├── assets/                   banner, icon, screens, timeline (+ SVG sources)
├── docs/                     INSTALL, HOW_IT_WORKS, PRIVACY, BUILDING, TROUBLESHOOTING
├── dist/                     release checksum
├── licenses/                 Inter font and adult-list licences
└── .github/                  CI and issue templates
```

## Contributing

Kind pull requests are welcome, especially new phrases, translations of the docs, and notes on how other browsers behave. See **[CONTRIBUTING.md](CONTRIBUTING.md)**.

## Credits and licence

Code is released under the **[MIT License](LICENSE)**. The typeface is **Inter** by Rasmus Andersson, under the [SIL Open Font License 1.1](licenses/Inter-OFL.txt). The adult-site fingerprints are built from [public lists](licenses/adult-lists.txt).

Stay Clean is an independent project. It is **not affiliated with or endorsed by** Swiggy, Zomato, Instagram, X, Google or Meta. All names belong to their owners.

<p align="center"><sub>Built for the quiet hours. Be kind to yourself. 🤍</sub></p>

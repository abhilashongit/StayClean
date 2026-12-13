# How it works

Stay Clean is a plain Java app with no third-party libraries. The logic that decides *whether to block* is pure Java and unit-tested without a phone.

## The pieces

| Piece | Role |
|---|---|
| **GuardService** (Accessibility) | Sees window changes, decides, and covers the screen. Primary guard. |
| **WatchdogService** (foreground) | Backup guard using Usage Access and a cover overlay if Accessibility stops. |
| **Schedule** | Phase maths in IST: ACTIVE, TAMPER, DAY. |
| **TrustedClock** | Network-time anchor (HEAD to Google/Cloudflare, `Date` header) combined with the boot clock. |
| **Targets** | Package names of watched apps and browsers; the decision table. |
| **Adult** | A bundled list of domain fingerprints, host name rules, explicit search words, and page wording (age gates, tube-site menus). |
| **TabClose / Closer** | Finds the right control in Chrome's UI and closes the tab, in layers. |
| **UsageMeter** | Instagram's 5-minutes-per-30 counter, saved across restarts. |
| **Rise / RiseLines** | The slide-to-rise screen and its paired lines. |
| **AdminReceiver** | Device Admin, so uninstall needs a deliberate step. |

## Phases (India Standard Time)

| Phase | Window | Behaviour |
|---|---|---|
| ACTIVE | 22:55 – 05:05 | Guard fully awake, watching every event. |
| TAMPER | 05:05 – 06:00 | Awake only to hold the settings-page lock until 6. |
| DAY | otherwise | Listens for events and polls only while a watched app is in front. |

Blocks inside ACTIVE:

- **Food apps:** 00:00 – 05:00
- **Instagram + X** (toggle on): 23:00 – 05:00
- **Tamper lock** on this app's settings pages: 23:00 – 06:00
- **Adult sites and the Instagram meter:** all day

Exact alarms wake the service at phase boundaries, and a boot or time-change receiver re-arms them.

## A block, step by step

1. A watched app comes to the foreground.
2. The decision table says "block".
3. A black overlay covers the screen at once (a single-flight gate prevents stacking).
4. The app is sent Home and its background process is killed, behind the cover.
5. **Slide to rise** waits on top: a line, a weighted slider with growing haptics, then gold light and a second line. It steps aside for calls and when the screen turns off.

## The adult filter

For supported browsers the guard reads the address bar (view-ids are reported via `flagReportViewIds`) and a fallback scan of visible text. Only the **host** is examined. If it matches, a black cover goes up silently, the slider screen follows once the tab is shut, and `Closer` tries, in order:

1. Long-press the tab-switcher button → **Close tab**
2. ⋮ menu → **Close tab**
3. Open the tab grid and close the current card
4. Back twice
5. Home + kill the browser process

This works in Incognito because it acts on the UI, not on browsing history.

## Clock safety

Blocking is the **OR** of the system clock and the trusted clock: if either says "blocked", it is blocked. Turning off automatic time or setting the date forward does not open the window.

## Known limits

Be realistic. This is a deterrent, not a security boundary.

- Safe Mode, `adb`, or a factory reset can remove it.
- By day you can switch off Accessibility or Device Admin. After a minute without Accessibility the phone is covered except calls, messages, banks and Settings, so removal stays possible from Settings.
- The order count is read from the words on screen. A redesign of Swiggy or Zomato, or another food app, can slip past it.
- Browser interfaces change. The closer has fallbacks, but a future Chrome update may need a patch. Reports welcome.
- The adult filter uses a domain list, name rules and page wording. It will still miss some sites and, rarely, flag a harmless one.
- Any app that opens web links is treated as a browser. In-app browsers inside other apps are not watched.
- Android and manufacturer battery managers can kill background services. Set battery to *Unrestricted* and, on aggressive skins, enable autostart for Stay Clean.

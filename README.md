# cube launcher

An Android home screen in the style of [winerar.github.io](https://winerar.github.io): six
full-screen faces of a cube, two inks, 1-unit lines, JetBrains Mono, all lowercase.
A personal app, built by CI and installed from this repository's Releases; it is not on any store.

Made for one phone: Xiaomi 14, HyperOS 3, Android 16 (it runs on Android 13 and newer).

Rules for working on it, commands and the agents: [CLAUDE.md](CLAUDE.md).

## Install

1. Open the latest [release](../../releases) on the phone and download `cube-*.apk`.
2. Allow the browser to install unknown apps when Android asks.
3. Open **cube** and tap **set as home**, or pick it in
   Settings → Apps → Default apps → Home screen.

To go back to the HyperOS launcher, pick it in the same setting; it is never removed.

## Decisions

### Look

- Lines and icons are painted with the **prism** gradient (default) or plain white
  (**black and white**), chosen in settings. **Invert** (white background) works with both.
- Icons, in order: our own line drawing → the app's monochrome layer (Android 13+), painted
  with the ink → a framed first letter. See [docs/icons.md](docs/icons.md).
- The interface is in **English and Spanish**, lowercase in both. It follows the system
  language and can be switched per app (Android's app language setting). Dates come from the
  locale: "sat 13 dec" / "sáb 13 dic".

### Faces

| face | content | needs |
| --- | --- | --- |
| home | clock, date, battery; what plays, with previous, play or pause, next (tap the title for the player); pinned apps | notification access, for the music only (a sideloaded APK must first allow restricted settings in app info; settings says how) |
| apps | every app, a–z | none |
| search | the keyboard opens at once; apps, then contacts, then the web; enter opens the first | contacts, asked in search |
| notes | one Markdown file, `notes.md`, in a folder you pick, so any cloud sync carries it; saved as you pause typing and when you leave the face | none (the system folder picker) |
| today | weather from Open-Meteo where the phone is (coarse location, rounded to about a km, last known fix first, never tracked), or for a city picked in settings, Buenos Aires by default; now and three days, cached, fetched only when the face opens and the copy is over 30 minutes old or for another place; the next 7 days of the calendar | internet; coarse location and calendar, each asked on the face |
| settings | pinned apps, theme, invert, icons, notes folder, language, default home | none |

The lock screen stays HyperOS's (a launcher cannot replace it). Settings can put the cube on
it: a still picture, or a live wallpaper that turns once a minute and draws only while the
lock screen is on.

Each permission is asked for only when its face is opened, and the face works (with less)
without it.

### Navigation

- HyperOS full-screen gestures stay: home, back, recents.
- The cube turns by its own swipes across the screen (not from the edges, which are the
  system's back) and by tapping the edge labels. Up and down swipes scroll a face's list
  first and turn the cube once it is at its end, as on the site.
- Where the faces sit: apps to the right of home, today to the left, notes behind; search
  above (swipe down on home, like a pull-down search), settings below.
- Home pressed while the launcher is in view turns back to home; coming back from an app
  lands on home without a turn. Back turns to home.

## Plan

1. **Probe** (this build, 0.1): becomes the home screen; a checklist for HyperOS gestures;
   1 px against 1 dp lines; every installed app's icon from four sources side by side
   (monochrome filled, monochrome outline, shape of the coloured icon, ours) in both themes.
2. The cube (0.2, done, waiting for the phone): turns, swipes, edge labels, invert; home
   (clock, date, battery, pinned apps), apps (a–z, long press: pin, app info), search
   (keyboard at once, accent-blind, enter opens the first app or searches the web),
   settings (theme, invert, icon source, home role, language, the probe).
3. Notes and today (0.3, done, waiting for the phone).
4. Music on home, contacts in search (0.4, done, waiting for the phone).
5. The icon pack, from the probe's list of apps.
6. Self-update from Releases (optional).

## Build

```sh
scripts/setup-sdk.sh   # Android SDK 36, once
scripts/build.sh       # → app/build/outputs/apk/release/app-release.apk
scripts/shots.sh       # screenshots of every screen, rendered on the JVM
scripts/check.sh       # everything before a commit
```

Kotlin, Jetpack Compose (no Material), Gradle 8.14, Android Gradle Plugin 8.13, compile and
target SDK 36, min SDK 33. Screenshots: Robolectric + Roborazzi.

CI (`.github/workflows/build.yml`) runs the checks on every push, and on `main` publishes a
signed APK as a release. Signing uses four repository secrets: `KEYSTORE_BASE64`,
`KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Without them the APK is signed with a
throwaway debug key, and each install replaces the app instead of updating it.

## License

The code is under the [MIT license](LICENSE).

Not covered by it:

- JetBrains Mono (`app/src/main/res/font/`): © The JetBrains Mono Project Authors, under the
  [SIL Open Font License 1.1](third_party/JetBrainsMono/OFL.txt).
- Logos of other apps drawn in `LineIcons.kt` are their owners' trademarks.

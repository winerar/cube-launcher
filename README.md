# cube

A live wallpaper for Android in the style of [winerar.github.io](https://winerar.github.io):
a cube in thin lines, in the prism or plain ink, on a black or white page.

Each of these is a setting of its own:

- **turning**: it turns slowly about all three axes, never repeating in a way the eye catches.
- **depth**: it stays put, floats near and far, or **bounces**: falls towards the screen, hits
  the glass with its nearest corner, and flies back; a ring spreads where it touched.
- **pages**: a swipe to the next home screen page turns it a quarter, under the finger.
- **taps**: a tap on an empty spot of the home screen gives it a quarter turn.

And for the look: lines in the prism or plain ink, a black or white page, a **solid** or
**glass** cube (glass shows the edges behind, dim), and a fading **trail** behind the edges.
It is drawn in real perspective with sharp, mitred corners, only while you see it, at most
60 frames a second.

The app has one screen: a live preview, the settings, and two buttons, one to set the
wallpaper, one to put a still cube on the lock screen for systems that allow no live
wallpaper there.

## Install

1. Download `cube-*.apk` from the [latest release](https://github.com/winerar/cube-launcher/releases/latest)
   on the phone and open it; allow installing from the browser when asked.
2. Open **cube** and tap **set as wallpaper →**, then choose the home screen, the lock
   screen or both.

Whether a tap reaches the wallpaper and whether pages turn it depends on the launcher: it
must report taps on empty space and page scrolling to the wallpaper (most do).

## Permissions

`SET_WALLPAPER` only, for the still lock screen picture; it is granted at install.

## Build

CI builds every push and publishes `main` as a release, signed with the key in the
repository secrets `KEYSTORE_BASE64` and `KEYSTORE_PASSWORD`. Locally: `scripts/setup-sdk.sh`
once, then `scripts/check.sh`.

JetBrains Mono is under the SIL Open Font License (`third_party/`).

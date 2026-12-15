# cube: rules for agents

A live wallpaper in the style of <https://winerar.github.io>: a cube in 1-unit lines, in the
prism or plain ink, drifting in space in perspective, near and far. It turns a quarter with
each home screen page and with a tap on an empty spot. One settings screen. Personal APK,
built by CI, installed from GitHub Releases on one phone (Xiaomi 14, HyperOS 3, Android 16).

## Commands

```sh
scripts/setup-sdk.sh        # once per machine: Android SDK 36 into /opt/android-sdk
scripts/build.sh [debug]    # build the APK (release by default) and print its path and size
scripts/check.sh            # strings, lint, tests, release build: run before every commit
```

`PicturesTest` writes every picture to `app/screenshots/*.png` (the still cube, eight
moments of the drift, the settings screen). After a change to the art or the screen, run it
and Read the PNGs: do not ask the user for a screenshot a test can render.

`tools/terrain/` holds the mountains work: scripts that fetch heights, land cover and
satellite colour for a real place, a WebGL2 renderer run in headless Chromium, and the
looks (realistic, cinematic, film). See its README. None of it ships in the APK.

## Map

- `art/Pose.kt` the cube in space: pose, drift over time, perspective, hidden edges. Plain
  arithmetic, no Android types, tested on the JVM.
- `art/CubeArt.kt` inks, prism, and drawing one frame on a Canvas.
- `wallpaper/Scene.kt` the moving cube for any surface: frames only while seen and moving.
- `wallpaper/Spin.kt` the turns from the home screens' scroll and from taps.
- `wallpaper/CubeWallpaper.kt` the WallpaperService. `wallpaper/Wallpapers.kt` the system
  picker and the still lock screen picture.
- `settings/` the one screen, plain views; `CubePreview` is the scene in a view.
- `Prefs.kt` three settings in SharedPreferences.

## Rules (the goals are light, fast, smooth)

- No UI toolkit: plain views and Canvas. No dependency beyond androidx.core without a reason in
  the commit message; check the APK size with `scripts/build.sh`.
- A frame allocates as little as it can and draws at most 60 times a second, and only while the
  wallpaper is seen and something moves. Nothing runs while hidden.
- Two inks and the line: `Ink`, the prism, 1 dp lines. No fills, shadows or radius.
- Every user-visible string is a resource in `values/` and `values-es/`, lowercase, same
  placeholders (`scripts/strings_check.py`).
- Comments say why, not what. No dead code.

## Git

- Work on a branch; merge to `main` only when the user says so. `main` builds the release.
- Run `scripts/check.sh` before every commit.
- Never commit a keystore, passwords or `local.properties`.

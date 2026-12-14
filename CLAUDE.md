# cube launcher: rules for agents

An Android home screen in the style of <https://winerar.github.io>: six full-screen faces of a
cube, two inks, 1-unit lines, JetBrains Mono, lowercase. Personal APK, built by CI, installed
from GitHub Releases on one phone (Xiaomi 14, HyperOS 3, Android 16). What to build is in
[README.md](README.md); how it is built is below.

## Commands

```sh
scripts/setup-sdk.sh        # once per machine: Android SDK 36 into /opt/android-sdk
scripts/build.sh [debug]    # build the APK (release by default) and print its path
scripts/shots.sh            # render every screenshot test to app/screenshots/*.png
scripts/check.sh            # strings, lint, tests, release build: run before every commit
python3 scripts/strings_check.py   # en/es strings only, in a second
./gradlew :app:testDebugUnitTest --tests '*ProbeScreenshotTest*' -Proborazzi.test.record=true
                            # one screenshot class, when iterating on one screen
```

## Work fast

- **See the screen without a phone.** Every screen has a Roborazzi screenshot test
  (`app/src/test/...ScreenshotTest.kt`) at the phone's size, 393 × 873 dp. After a UI change,
  run the one test class, then Read the PNG and look at it. Do not ask the user for a
  screenshot of something a test can render.
- **Only the phone can show** system behaviour: gestures, the home role, real app icons,
  notification access. Batch those questions into one test build with a checklist on screen.
- **Parallel work goes to the agents in `.claude/agents/`**, one per independent piece
  (a face, a set of icons, translations). Give each the files it owns; two agents never edit
  the same file.
- Gradle keeps the daemon and the build cache warm; the first build is slow, later ones are
  seconds. Don't run `clean` unless a build is really stuck.
- Maven Central sometimes answers 429 (rate limit). Wait a minute and run again; Gradle keeps
  what it already downloaded. Don't change repositories to work around it.

## Design rules

- **Tokens only.** Every size, colour, type setting and duration comes from
  `ui/Tokens.kt` (ported from the site's `tokens.css` and `motion.ts`). A composable never has
  a bare `dp`, `sp`, colour or millisecond value. A new value goes into `Tokens.kt` with a
  comment saying what it is for.
- **Two inks and the line.** `Ink.fg` / `Ink.bg`; every line, frame and icon is painted with
  `inkBrush(lines)` (prism or white) at `Lw`. No fills, no shadows, no radius, no ripple.
- **Text** goes through `Txt` (one font, lowercase). Every user-visible string is a resource in
  both `values/strings.xml` and `values-es/strings.xml`, lowercase, same placeholders. Never a
  string literal in Kotlin except symbols like "—".
- **Icons** are 24-unit paths in `icons/LineIcons.kt`, 1-unit strokes, square ends, drawn on a
  24 grid with 2 units of margin; mapped by package name. See `docs/icons.md`.
- **Accessibility**: tap targets at least 48 dp (`Space.s7`), icons without text get a
  content description, everything works with TalkBack and with large fonts.

## Map

See [docs/architecture.md](docs/architecture.md) for layers and the reasons behind them.

- `CubeApp.kt` the process graph; `MainActivity.kt`; `Launcher.kt` wiring.
- `cube/` model, state machine, scene, swipes, face frame. `faces/` one file per face.
- `data/` prefs, apps repository, search. `icons/` entry, masks, our pack.
  `system/` intents, clock, battery. `ui/` tokens and atoms. `probe/` the test screen.

## Performance rules (the goals are light, fast, smooth)

- Nothing in a turn may compose or lay out: animate through `graphicsLayer { }` lambdas
  and draw-phase state reads only.
- No `CompositingStrategy.Offscreen`, `saveLayer` or `alpha` < 1 on list items or icons.
- Bitmaps are made off the main thread and reused; never decode or scale in composition.
- Lazy lists: stable `key` and `contentType` on every item.
- Remember objects that are compared by identity (palettes, brushes, paths, formatters).
- No timers for things the system broadcasts (time, battery, packages).
- No new dependency without a reason in the commit message; check the APK size
  (`scripts/build.sh`) when adding one.

## Code rules

- Kotlin + Jetpack Compose, no Material components (the look is our own), no new dependency
  without a reason written in the commit message.
- One concern per file. Screens read system state in a thin wrapper and draw from plain state
  in a `...Content` composable, so tests can render them.
- Heavy work (icons, app lists, files) runs off the main thread (`Dispatchers.Default`/`IO`).
- Ask for the fewest permissions; each one is justified in `README.md` next to the face that
  needs it.
- Comments say why, not what. No dead code, no TODOs without an issue.

## Git

- Work on a branch; merge to `main` only when the user says so. `main` builds the release.
- Run `scripts/check.sh` before every commit, and render and look at the screenshots of any
  screen the commit touches.
- Never commit a keystore, passwords or `local.properties`.
- Commit messages: what changed and why, in plain English.

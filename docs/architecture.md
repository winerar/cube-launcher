# Architecture

The goals, in order: **light, fast, smooth**. Every choice below follows from them.

## Layers

```
CubeApp (process)            prefs · apps repository · system actions; plain constructors
  └─ MainActivity            edge to edge, home presses, resumes
      └─ Launcher            the only place that knows settings, apps and the system
          └─ Cube            scene, turns, swipes, face frames
              └─ faces/*     plain values in, callbacks out; no system calls
```

| package | owns | rule |
| --- | --- | --- |
| `cube/` | `Nav` (pure model, unit-tested), `CubeState` (turn state machine), `Cube` (scene), `Swipes`, `FaceFrame` | knows nothing about apps or settings |
| `faces/` | one file per face; `Shared` app row and icon | draws from parameters; the stateful wrapper only reads clocks and the like |
| `data/` | `Prefs` (SharedPreferences as Compose state), `AppsRepository` (apps and icons, process-wide), `AppSearch` (pure) | no Compose UI |
| `data/notes/` | `NotesFile` (interface) and `SafNotesFile` (a file in a picked folder), `NotesEditor` (debounced saving, reload when clean) | the editor never loses typing: a reload waits for unsaved text, a write is never cancelled half-way |
| `data/today/` | `Place` (rounding, choice: phone, city, Buenos Aires; request URLs; city search), `Weather` (parsing, sky words), `WeatherRepository` (file cache keyed by place, fetch on demand), `Agenda` (calendar instances, grouping by day) | no background work: today fetches when it is opened |
| `icons/` | `AppEntry` (immutable), `Masks` (bitmap work), `LineIcons` (our pack) | runs off the main thread |
| `system/` | `SystemActions` (every intent, never throws), `Clock` (minute tick, battery), `Location` (coarse fix and town name, LocationManager and Geocoder, no Play services), `Media` (the playing session through notification access, watched only while home is on screen), `Contacts` (the provider's filter, read while typing) | the only code that starts activities |
| `art/` | `CubeArt`: the cube as lines (any turn, hidden edges dropped), its paint, one frame | plain `android.graphics`, shared by the still and the live wallpaper |
| `ui/` | `Tokens`, `Atoms` | the design system; no logic |

## Light

- Dependencies: Compose ui and foundation, activity, core, profileinstaller. No Material, no
  DI framework, no ViewModel, no DataStore, no image loader. Each would cost more than the
  code it saves. A new one needs a reason in the commit message.
- The font is subset to what is drawn (`scripts/subset-font.sh`): 66 KB instead of 300 KB.
- Release: R8 with resource shrinking, one ABI (arm64-v8a), no Kotlin reflection metadata.

## Fast

- `CubeApp` reads settings and starts building icons before the activity exists.
- The app list lives in the process, not in a screen: a recreated activity draws at once,
  and a package change reads only that package again.
- Icon masks are built once per app on `Dispatchers.Default`; the tinted copy is baked once
  per palette, so drawing an icon is one bitmap draw.
- profileinstaller applies Compose's baseline profile and ours (`baseline-prof.txt`) on a
  sideloaded install, so the first runs are compiled, not interpreted.

## Smooth

- All six faces are composed and measured up front; only the faces in view are placed.
  A turn never composes or lays out anything: it changes two layers' transforms, read in
  the draw phase (`graphicsLayer { }` lambdas reading state).
- Progress is plain state, written by the finger or by `animate`, read only in draw.
- No offscreen layers per item; one `graphicsLayer` per moving face.
- Lazy lists use stable keys and content types; `AppEntry` is `@Immutable`, so rows skip.
- Music: session callbacks while the launcher is started, nothing when it is not; the
  notification listener asks for ongoing notifications only and does nothing with them.
- The turning lock screen cube draws 30 frames a second on the GPU canvas only while it is
  visible; hidden (screen off, behind the opaque launcher) it schedules nothing.
- Contacts are looked up after a 150 ms pause in typing, at most six, off the main thread.
- The clock follows the system's minute tick, not a timer. The weather is fetched when
  today opens and its copy is stale, never in the background.
- Debug builds run StrictMode: disk or network on the main thread shows in logcat.

## Checks

- `scripts/check.sh`: strings, lint (warnings are errors), unit tests, screenshot tests,
  release build. Kotlin warnings are errors too.
- Unit tests: `NavTest`, `AppSearchTest`, `MasksTest`, `PrefsTest`, `NotesEditorTest`,
  `WeatherTest` (parsing, cache by place and age, bad answers, offline search), `PlaceTest`
  (rounding, choice, URLs, city search), `AgendaTest` (all-day dates, time zones),
  `FolderNameTest`, `PickTest` (which player home shows), `ContactsTest` (order, one row a person), `LockWallpaperTest` (the cube's lines at
  every turn, the period, ink, lock screen only; renders `lock-*.png` to look at). Time-dependent code takes a clock and a dispatcher, so tests run in
  virtual time.
- Screenshots: every face, a turn caught a third of the way, invert, Spanish.

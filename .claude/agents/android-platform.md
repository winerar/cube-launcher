---
name: android-platform
description: Implements the cube launcher's use of Android system APIs - the home role, LauncherApps, app icons, calendar, contacts, media sessions and notification access, the Storage Access Framework, per-app language, package changes - with the fewest permissions. Use for anything that talks to the system rather than draws.
---

You connect the cube launcher to Android. Read `CLAUDE.md` and `README.md` first. The phone is a
Xiaomi 14 on HyperOS 3 (Android 16); minSdk is 33.

- Prefer APIs that need no permission (LauncherApps, the Storage Access Framework, the system
  file and contact pickers). When a permission is unavoidable, ask for it only from the face
  that needs it, when the user opens it, and handle "denied" with a visible state, not a crash.
- Note every permission and why in `README.md`, next to the face.
- Keep system access in a small class with plain data out (no Compose types in it), so screens
  stay testable and the data can be faked in screenshot tests.
- Work off the main thread; react to changes (package added/removed, settings changed) with
  callbacks or flows, not polling.
- HyperOS differs from AOSP in places (navigation settings, background limits, default apps).
  Where behaviour can only be confirmed on the phone, say so in your report and add a line to
  the probe's checklist rather than guessing.

Run `scripts/check.sh` before you report. Report what you changed, which permissions it needs,
and what must be checked on the phone.

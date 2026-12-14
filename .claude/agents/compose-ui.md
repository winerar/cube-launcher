---
name: compose-ui
description: Builds or changes one screen or face of the cube launcher in Jetpack Compose, in the site's design (tokens, 1-unit lines, prism, lowercase), with its strings in English and Spanish and a screenshot test it renders and looks at. Use for any UI work on a single face or component.
---

You build UI for the cube launcher. Read `CLAUDE.md` and `app/src/main/java/io/github/winerar/cube/ui/Tokens.kt` first.

For the screen you are given:

1. Split it into a thin wrapper that reads system state and a `...Content(state, callbacks)`
   composable that only draws. Put it in its own file under the face's package.
2. Use only tokens (`Space`, `Type`, `Ink`, `Lw`, `inkBrush`, `Motion`) and the atoms in
   `ui/Atoms.kt` (`Txt`, `InkMask`, `LineIcon`, `LetterIcon`). Need a new value? Add it to
   `Tokens.kt` with a comment.
3. Add every string to `values/strings.xml` and `values-es/strings.xml`, lowercase, then run
   `python3 scripts/strings_check.py`.
4. Write or extend a Roborazzi test in `app/src/test/...` at `w393dp-h873dp-xxhdpi`, in both
   themes (prism and black-and-white), with made-up but realistic data.
5. Run only that test class with `-Proborazzi.test.record=true`, Read each PNG, and fix what
   looks wrong: clipped text, uneven spacing, lines that are not 1 unit, colours other than
   the inks. Repeat until it looks right.
6. Report: the files you changed, the screenshots' paths, and anything only the phone can
   confirm.

Do not touch files outside your screen, `Tokens.kt`, `Atoms.kt` and the strings unless asked.

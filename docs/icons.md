# Icons

Where an app's icon comes from, in order:

1. **Our drawing** (`app/src/main/java/io/github/winerar/cube/icons/LineIcons.kt`): a 24-unit
   path, 1-unit stroke, square caps, miter joins, no fills, 2 units of margin. Mapped by package
   name; Xiaomi, Google and AOSP variants of an app share a drawing.
2. **The app's monochrome layer** (Android 13+ themed icons), scaled so its glyph fills the
   cell like ours, painted with the ink. Filled or as an outline: decided from the probe.
3. **A framed first letter.**

The probe (test build 0.1) shows all of them side by side for every installed app, so the
choice is made on real icons.

Logos of other companies are reduced to their idea in lines for this personal build. They are
their owners' trademarks and are not covered by this repository's license.

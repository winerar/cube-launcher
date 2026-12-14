#!/usr/bin/env bash
# Rebuilds app/src/main/res/font/jetbrains_mono.ttf: the variable JetBrains Mono cut down to
# the characters the launcher draws (Latin with Spanish, Cyrillic for app names, punctuation,
# arrows), no ligatures, no hinting. 300 KB -> 66 KB. Needs fonttools (pip install fonttools).
set -euo pipefail
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
curl -fsSL -o "$tmp/full.ttf" \
	"https://raw.githubusercontent.com/JetBrains/JetBrainsMono/master/fonts/variable/JetBrainsMono%5Bwght%5D.ttf"
pyftsubset "$tmp/full.ttf" \
	--unicodes="U+0020-007E,U+00A0-017F,U+0400-045F,U+2010-2027,U+2030-203A,U+20AC,U+2190-2193,U+2197,U+2212,U+2116,U+22EE" \
	--layout-features='' --no-hinting --desubroutinize \
	--output-file=app/src/main/res/font/jetbrains_mono.ttf
rm -rf "$tmp"
ls -l app/src/main/res/font/jetbrains_mono.ttf

package io.github.winerar.cube.ui

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.winerar.cube.R

// Design tokens, ported from the site's src/styles/tokens.css. Every size, colour and
// type setting in the app comes from here; composables never invent numbers.

/** Two inks. Invert swaps them. */
object Ink {
	val fg = Color.White
	val bg = Color.Black
}

/** The prism: the site's oklch(0.8 0.19 215 / 285 / 350), converted to sRGB. */
val PrismColors = listOf(Color(0xFF00D9FF), Color(0xFFB3A8FF), Color(0xFFFF84CF))

/** How lines and icons are painted: the theme picked in settings. */
enum class Lines { Prism, Mono }

/** The paint for every line and icon; diagonal across whatever it fills, like the site's 135deg. */
fun inkBrush(lines: Lines): Brush =
	if (lines == Lines.Prism) Brush.linearGradient(PrismColors) else SolidColor(Ink.fg)

/** Every line is this thick (1 CSS px on the site is about 1 dp on a phone). */
val Lw = 1.dp

/** Space: a 4 dp grid, seven steps. */
object Space {
	val s1 = 4.dp
	val s2 = 8.dp
	val s3 = 12.dp
	val s4 = 16.dp
	val s5 = 24.dp
	val s6 = 32.dp
	val s7 = 48.dp
}

/** Type: one family, seven sizes, two weights, two trackings. */
object Type {
	val stepM1 = 12.sp
	val step0 = 14.sp
	val step1 = 18.sp
	val step2 = 24.sp
	val step3 = 32.sp
	val step4 = 56.sp
	val step5 = 112.sp
	val lh = 1.6f
	val track = 0.08.em
	val trackTight = (-0.04).em
}

/** Every icon is this big. */
val IconSize = Space.s6

/** JetBrains Mono, variable, at the two weights the site draws. */
@OptIn(ExperimentalTextApi::class)
val Mono = FontFamily(
	Font(R.font.jetbrains_mono, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
	Font(R.font.jetbrains_mono, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

/** Motion: one curve, three speeds (ms). */
object Motion {
	const val fast = 140
	const val base = 240
	const val slow = 480
}

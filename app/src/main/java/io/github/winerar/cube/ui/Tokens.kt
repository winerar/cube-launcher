package io.github.winerar.cube.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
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

/** The prism for the inverted (white) page: the site's oklch(0.6 0.24 …), darker so it reads on white. */
val PrismColorsInverted = listOf(Color(0xFF009BD8), Color(0xFF7A5AFF), Color(0xFFDE1994))

/** How lines and icons are painted: the theme picked in settings. */
enum class Lines { Prism, Mono }

/** The inks in use: text, page, and the paint of every line and icon. */
@Immutable
class Palette(val fg: Color, val bg: Color, val brush: Brush)

/** The palette for a theme and an invert setting. */
fun palette(lines: Lines, inverted: Boolean): Palette {
	val fg = if (inverted) Ink.bg else Ink.fg
	val bg = if (inverted) Ink.fg else Ink.bg
	val brush = when {
		lines == Lines.Mono -> SolidColor(fg)
		inverted -> Brush.linearGradient(PrismColorsInverted)
		else -> Brush.linearGradient(PrismColors)
	}
	return Palette(fg, bg, brush)
}

/** The palette every composable draws with; the launcher provides it from settings. */
val LocalPalette = staticCompositionLocalOf { palette(Lines.Prism, inverted = false) }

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

/** The cube's turn, from the site's motion.ts; shorter, since a home screen is used all day. */
object Turn {
	/** One 90° turn, in ms (the site takes 1100). */
	const val duration = 640
	/** Each turn of a two-turn move takes this share of a single turn. */
	const val legShare = 0.6f
	/** How far the cube backs away mid-turn, as a share of its size. */
	const val pull = 0.12f
	/** Camera distance, in screen sizes. */
	const val perspective = 2f
}

/** Swipes that turn the cube, from the site's motion.ts. */
object Swipe {
	/** Sideways wins over up-and-down when it is this many times longer. */
	const val sideways = 1.2f
	/** A finger can drag a turn at most this far; the rest is the release. */
	const val maxShare = 0.98f
	/** A turn let go past this share arrives… */
	const val arriveAt = 0.25f
	/** …or past this share, if flicked faster than flickSpeed (share per ms). */
	const val flickAt = 0.05f
	const val flickSpeed = 0.0015f
	/** The released rest of a turn plays at this share of the normal duration. */
	const val release = 0.8f
	/** A short leg (a swipe springing back) still takes this share of a turn. */
	const val minShare = 0.35f
}

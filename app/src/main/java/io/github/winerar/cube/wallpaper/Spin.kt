package io.github.winerar.cube.wallpaper

import kotlin.math.PI
import kotlin.math.roundToInt

/** A quarter turn: what a page of the home screen, or a tap, turns the cube by. */
const val QUARTER = (PI / 2).toFloat()

/** A tap's quarter turn takes this long, in ms: the site's turn, made shorter. */
const val TAP_MS = 640L

/**
 * How far the home screens' scroll turns the cube: a quarter turn a page, so the cube
 * follows the finger across pages. [offset] runs 0 to 1 over all the pages and [step] is
 * the share of one page, both as the launcher reports them; no pages, no turn.
 */
fun scrollSpin(offset: Float, step: Float): Float {
	if (step <= 0f || step > 1f) return 0f
	val pages = (1 / step).roundToInt() + 1
	return -offset * (pages - 1) * QUARTER
}

/**
 * The quarter turns that taps give the cube. Each tap adds a quarter turn to where it is
 * headed; it gets there fast and settles slowly, as a pushed thing does. Times are ms.
 */
class TapSpin {
	private var from = 0f
	private var to = 0f
	private var start = Long.MIN_VALUE

	/** A tap at [now]: one more quarter turn, from wherever the cube is in the last one. */
	fun tap(now: Long) {
		from = at(now)
		to += QUARTER
		start = now
	}

	/** The turn at [now]. */
	fun at(now: Long): Float {
		val t = progress(now)
		val eased = 1 - (1 - t) * (1 - t) * (1 - t)
		return from + (to - from) * eased
	}

	/** True while a tap's turn is still playing. */
	fun moving(now: Long): Boolean = progress(now) < 1f

	private fun progress(now: Long): Float =
		if (start == Long.MIN_VALUE) 1f else ((now - start).toFloat() / TAP_MS).coerceIn(0f, 1f)
}

package io.github.winerar.cube.cube

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.winerar.cube.ui.Swipe
import io.github.winerar.cube.ui.Turn
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** A turn in progress: from one position to the next, towards one edge. */
class Turning(val from: Pos, val to: Pos, val dir: Dir)

/** Ease in-out cubic, as on the site: slow off the mark, slow into place. */
private val EaseInOutCubic = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)

/**
 * The cube's state machine, ported from the site's useTurns: where it is, the turn in
 * progress, and the ways to turn it (animated, step by step to a face, or by a finger).
 * Progress is plain state read only in draw layers, so a turn redraws without recomposing.
 */
@Stable
class CubeState(start: Pos = at(FaceId.Home)) {
	var pos by mutableStateOf(start)
		private set
	var turn by mutableStateOf<Turning?>(null)
		private set
	/** How far the current turn is, 0 → 1. */
	var progress by mutableFloatStateOf(0f)
		internal set
	/** How far the whole move is, for the pull-back: a two-turn move backs away once. */
	var away by mutableFloatStateOf(0f)
		internal set
	/** True while a turn plays or a finger holds the cube. */
	internal var busy = false

	/** The scrolling list of each face, so a vertical swipe scrolls it before it turns the cube. */
	internal val scrolls = mutableMapOf<FaceId, ScrollableState>()

	/** Lays out the next face beside the current one. */
	internal fun begin(dir: Dir): Turning = Turning(pos, step(pos, dir), dir).also { turn = it }

	private fun finish(t: Turning, arrived: Boolean) {
		if (arrived) pos = t.to
		turn = null
		progress = 0f
		away = 0f
		busy = false
	}

	/** Plays a turn from p0 to p1 (1 arrives, 0 springs back). */
	internal suspend fun play(t: Turning, p0: Float, p1: Float, speed: Float = 1f) {
		busy = true
		val ms = (Turn.duration * speed * max(Swipe.minShare, abs(p1 - p0))).toInt()
		try {
			animate(p0, p1, animationSpec = tween(ms, easing = EaseInOutCubic)) { v, _ ->
				progress = v
				away = v
			}
		} finally {
			finish(t, p1 == 1f)
		}
	}

	/** Turns one face towards an edge. */
	suspend fun turnTo(dir: Dir) {
		if (busy) return
		busy = true
		play(begin(dir), 0f, 1f)
	}

	/** Turns to a face by the shortest way; two turns play as one move. */
	suspend fun goTo(face: FaceId) {
		if (busy) return
		val path = route(pos, face)
		if (path.isEmpty()) return
		busy = true
		val n = path.size
		val ms = (Turn.duration * if (n > 1) Turn.legShare * n else 1f).toInt()
		var i = 0
		var t = begin(path[0])
		try {
			animate(0f, 1f, animationSpec = tween(ms, easing = EaseInOutCubic)) { k, _ ->
				// which turn of the move this frame falls in, and how far into it
				val leg = min(floor(k * n).toInt(), n - 1)
				if (leg > i) {
					pos = t.to
					i = leg
					t = begin(path[i])
				}
				progress = k * n - i
				away = k
			}
		} finally {
			finish(t, true)
		}
	}

	/** Puts a face in front at once: coming back from an app, there is nothing to watch. */
	fun jump(face: FaceId) {
		if (busy) return
		pos = at(face)
	}
}

package io.github.winerar.cube.wallpaper

import android.graphics.Canvas
import android.os.SystemClock
import android.view.Choreographer
import io.github.winerar.cube.art.CubeArt
import io.github.winerar.cube.art.Depth
import io.github.winerar.cube.art.Motion
import io.github.winerar.cube.art.TRAIL_MS
import io.github.winerar.cube.art.Pose
import io.github.winerar.cube.art.driftAt
import io.github.winerar.cube.art.sinceHit

/** Frames are at most this often, in ns: 60 a second, even on a 120 Hz screen. */
private const val FRAME_NS = 1_000_000_000L / 60 - 1_000_000L

/**
 * The moving cube, for whatever surface shows it: the wallpaper and the preview in
 * settings. It asks for frames only while something moves and while it is [shown]:
 * hidden, it costs nothing. [paint] draws one frame on the surface.
 */
class Scene(
	private var art: CubeArt,
	private var motion: Motion,
	private val paint: (draw: (Canvas, Int, Int) -> Unit) -> Unit,
) : Choreographer.FrameCallback {
	private val taps = TapSpin()
	private var scroll = 0f
	private var shown = false
	private var asked = false
	private var last = 0L
	private var dirty = true

	/** The scroll's turn and the tap's turn, around the screen's vertical axis. */
	private fun spin(now: Long) = scroll + taps.at(now)

	private fun pose(now: Long): Pose = driftAt(now, motion)

	private var lastMoved = Long.MIN_VALUE / 2

	// with a trail, frames go on until the trail behind the last move has faded
	private fun moving(now: Long): Boolean {
		val moves = motion.turning || motion.depth != Depth.Still || taps.moving(now)
		if (moves) lastMoved = now
		return moves || (art.trail && now - lastMoved < TRAIL_MS)
	}

	fun show(visible: Boolean) {
		shown = visible
		if (visible) frame() else stop()
	}

	fun theme(art: CubeArt, motion: Motion) {
		this.art = art
		this.motion = motion
		frame()
	}

	fun scrollTo(spin: Float) {
		if (spin == scroll) return
		scroll = spin
		lastMoved = SystemClock.uptimeMillis()
		frame()
	}

	fun tap(now: Long) {
		taps.tap(now)
		frame()
	}

	/** Draws now. Also how a new surface size gets its first frame. */
	fun drawNow(now: Long) = paint { canvas, w, h -> render(canvas, w, h, now) }

	/** The frame at [now], on [canvas]. */
	fun render(canvas: Canvas, width: Int, height: Int, now: Long) {
		val since = if (motion.depth == Depth.Bounce) sinceHit(now) else null
		val hitPose = since?.let { driftAt(now - it, motion) }
		art.draw(canvas, width, height, pose(now), spin(now), since, hitPose, now)
	}

	private fun frame() {
		dirty = true
		if (!shown || asked) return
		asked = true
		Choreographer.getInstance().postFrameCallback(this)
	}

	private fun stop() {
		asked = false
		Choreographer.getInstance().removeFrameCallback(this)
	}

	override fun doFrame(frameTimeNanos: Long) {
		asked = false
		if (!shown) return
		val now = frameTimeNanos / 1_000_000
		if (frameTimeNanos - last >= FRAME_NS) {
			last = frameTimeNanos
			dirty = false
			drawNow(now)
		}
		// too soon after the last frame: keep what changed for the next one
		if (moving(now) || dirty) frame()
	}
}

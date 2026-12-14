package io.github.winerar.cube.art

import android.graphics.Canvas
import android.graphics.LightingColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader

// The cube as a picture: the site's two inks and its 1-unit line, in perspective. Used by
// the wallpaper, the preview in settings and the still lock screen.

/** Two inks; invert swaps them. */
object Ink {
	const val WHITE = 0xFFFFFFFF.toInt()
	const val BLACK = 0xFF000000.toInt()
}

/** The prism: the site's oklch(0.8 0.19 215 / 285 / 350), converted to sRGB. */
val PRISM = intArrayOf(0xFF00D9FF.toInt(), 0xFFB3A8FF.toInt(), 0xFFFF84CF.toInt())

/** The prism for the white page: the site's oklch(0.6 0.24 …), darker so it reads on white. */
val PRISM_INVERTED = intArrayOf(0xFF009BD8.toInt(), 0xFF7A5AFF.toInt(), 0xFFDE1994.toInt())

/** How the lines are painted. */
enum class Lines { Prism, Mono }

/** The cube's edge seen corner-on at rest, as a share of the screen's width. */
const val EDGE_SHARE = 0.23f

/** Where the cube's centre sits, as a share of the height: below the lock screen's clock. */
const val CENTRE_SHARE = 0.55f

/** A line at rest is this many dp thick: the site's 1 px. */
private const val LINE_DP = 1f

/** The farthest edge keeps this share of the ink, the nearest all of it. */
private const val FAR_INK = 0.3f

/** Shades of depth: enough steps that no edge visibly jumps between two. */
private const val SHADES = 32

/** The trail: how long a past edge stays, and how often one is kept, in ms. */
const val TRAIL_MS = 450L
private const val TRAIL_STEP_MS = 30L
private const val TRAIL_KEPT = (TRAIL_MS / TRAIL_STEP_MS + 1).toInt()

/** The newest past edge keeps this share of its ink; older ones less, down to none. */
private const val TRAIL_INK = 0.45f

/** The ring where the cube hits the glass: how long it spreads, in ms, and how wide it gets. */
const val RING_MS = 700L
private const val RING_SHARE = 0.2f

/**
 * Draws the cube for one theme. Holds its paint and buffers, so a frame allocates nothing
 * here; make a new one when the theme changes.
 */
class CubeArt(
	val lines: Lines,
	val inverted: Boolean,
	density: Float,
	val seeThrough: Boolean = false,
	val trail: Boolean = false,
) {
	/** The page behind the cube. */
	val page = if (inverted) Ink.WHITE else Ink.BLACK

	/** The ink of a plain line, and of text around the cube. */
	val ink = if (inverted) Ink.BLACK else Ink.WHITE

	private val line = LINE_DP * density
	private val edges = edgeBuffer()
	private val gradient = Matrix()

	// the prism runs corner to corner across a unit square, scaled to the cube each frame
	private val prism = if (lines == Lines.Prism) {
		LinearGradient(-1f, -1f, 1f, 1f, if (inverted) PRISM_INVERTED else PRISM, null, Shader.TileMode.CLAMP)
	} else {
		null
	}

	private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
		style = Paint.Style.STROKE
		strokeCap = Paint.Cap.ROUND
		color = ink
		shader = prism
	}

	// Far edges are mixed towards the page, not made see-through: an opaque line drawn over
	// another at a corner leaves no brighter spot where the two overlap.
	private val shades = Array(SHADES + 1) { i ->
		val k = i.toFloat() / SHADES
		LightingColorFilter(grey(k), if (inverted) grey(1 - k) else 0)
	}

	private fun shade(k: Float) = shades[(k * SHADES).toInt().coerceIn(0, SHADES)]

	// the trail: past frames' edges, a ring of them, each with its time
	private val past = if (trail) Array(TRAIL_KEPT) { edgeBuffer() } else emptyArray()
	private val pastCount = IntArray(TRAIL_KEPT)
	private val pastTime = LongArray(TRAIL_KEPT) { Long.MIN_VALUE }
	private var newest = -1

	private val order = IntArray(12)
	private val point = FloatArray(2)

	/**
	 * One frame at [now] (ms): the page, then the cube at [pose], spun by [spin]. [sinceHit]
	 * is how long ago it hit the glass at [hitPose]; a ring spreads there for [RING_MS].
	 * With a [trail], the edges of the frames before fade out behind it.
	 */
	fun draw(
		canvas: Canvas,
		width: Int,
		height: Int,
		pose: Pose,
		spin: Float = 0f,
		sinceHit: Long? = null,
		hitPose: Pose? = null,
		now: Long = 0L,
	) {
		canvas.drawColor(page)
		val cx = width / 2f
		val cy = height * CENTRE_SHARE
		val edge = width * EDGE_SHARE
		val distance = distanceOf(pose, spin)
		prism?.let {
			// the gradient spans the cube as it now appears, near or far
			val r = edge * 1.6f * DISTANCE / distance
			gradient.setScale(r, r)
			gradient.postTranslate(cx, cy)
			it.setLocalMatrix(gradient)
		}
		if (sinceHit != null && hitPose != null && sinceHit < RING_MS) ring(canvas, width, cx, cy, edge, hitPose, spin, sinceHit)
		val n = cubeEdges(pose, spin, cx, cy, edge, edges, seeThrough)
		if (trail) trail(canvas, now, n)
		// far to near, so the near edges lie on top where they meet or cross
		for (i in 0 until n) order[i] = i
		for (i in 1 until n) {
			val k = order[i]
			var j = i - 1
			while (j >= 0 && edges[order[j] * EDGE_FLOATS + 4] > edges[k * EDGE_FLOATS + 4]) {
				order[j + 1] = order[j]
				j--
			}
			order[j + 1] = k
		}
		for (i in 0 until n) {
			val o = order[i] * EDGE_FLOATS
			val depth = edges[o + 4]
			// nearer is thicker and stronger, as perspective and air make it
			paint.strokeWidth = line * DISTANCE / (distance - depth)
			paint.colorFilter = shade(inkAt(depth))
			canvas.drawLine(edges[o], edges[o + 1], edges[o + 2], edges[o + 3], paint)
		}
		paint.colorFilter = null
	}

	/**
	 * Draws the kept past edges, oldest and faintest first, thin, then keeps this frame's
	 * [n] edges if a step has passed since the last kept.
	 */
	private fun trail(canvas: Canvas, now: Long, n: Int) {
		paint.strokeWidth = line
		for (step in TRAIL_KEPT - 1 downTo 0) {
			val i = Math.floorMod(newest - step, TRAIL_KEPT)
			if (newest < 0 || pastTime[i] == Long.MIN_VALUE) continue
			val age = now - pastTime[i]
			if (age !in 0 until TRAIL_MS) continue
			val fade = 1 - age.toFloat() / TRAIL_MS
			val buffer = past[i]
			for (e in 0 until pastCount[i]) {
				val o = e * EDGE_FLOATS
				paint.colorFilter = shade(TRAIL_INK * fade * fade * inkAt(buffer[o + 4]))
				canvas.drawLine(buffer[o], buffer[o + 1], buffer[o + 2], buffer[o + 3], paint)
			}
		}
		if (newest < 0 || now - pastTime[newest] >= TRAIL_STEP_MS || now < pastTime[newest]) {
			newest = (newest + 1) % TRAIL_KEPT
			edges.copyInto(past[newest], 0, 0, n * EDGE_FLOATS)
			pastCount[newest] = n
			pastTime[newest] = now
		}
	}

	/** A thin circle spreading from where the corner touched the glass, fading as it goes. */
	private fun ring(canvas: Canvas, width: Int, cx: Float, cy: Float, edge: Float, hitPose: Pose, spin: Float, since: Long) {
		val t = since.toFloat() / RING_MS
		val spread = 1 - (1 - t) * (1 - t)
		nearestCorner(hitPose, spin, cx, cy, edge, point)
		paint.strokeWidth = line
		paint.colorFilter = null
		paint.alpha = (255 * (1 - t)).toInt()
		canvas.drawCircle(point[0], point[1], width * RING_SHARE * spread, paint)
		paint.alpha = 255
	}
}

private fun grey(k: Float): Int {
	val v = (255 * k).toInt().coerceIn(0, 255)
	return 0xFF000000.toInt() or (v shl 16) or (v shl 8) or v
}

/** The share of ink an edge at [depth] keeps: [FAR_INK] at the back, all of it in front. */
fun inkAt(depth: Float): Float {
	val t = ((depth + 1.2f) / 2.4f).coerceIn(0f, 1f)
	return FAR_INK + (1 - FAR_INK) * t
}

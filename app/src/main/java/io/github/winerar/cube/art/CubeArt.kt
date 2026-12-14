package io.github.winerar.cube.art

import android.graphics.Canvas
import android.graphics.LightingColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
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

/** Edges seen only through glass keep this share of the ink. */
private const val BACK_INK = 0.32f

/** Shades of ink: enough steps that a fading trail shows no jump between two. */
private const val SHADES = 32

/** The trail: how long a past frame stays, and how often one is kept, in ms. */
const val TRAIL_MS = 450L
private const val TRAIL_STEP_MS = 30L
private const val TRAIL_KEPT = (TRAIL_MS / TRAIL_STEP_MS + 1).toInt()

/** The newest past frame keeps this share of its ink; older ones less, down to none. */
private const val TRAIL_INK = 0.45f

/** The ring where the cube hits the glass: how long it spreads, in ms, and how wide it gets. */
const val RING_MS = 700L
private const val RING_SHARE = 0.2f

/**
 * Draws the cube for one theme. Holds its paint, paths and buffers, so a frame allocates
 * nothing; make a new one when the theme changes.
 *
 * Edges are stroked as joined lines, not one by one: where a line turns at a corner the
 * join is mitred, sharp like the site's frames, and no two line ends overlap there.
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
	private val gradient = Matrix()
	private val now = Projection()
	private val hit = Projection()
	private val path = Path()
	private val used = BooleanArray(12)
	private val degree = IntArray(8)

	// the prism runs corner to corner across a unit square, scaled to the cube each frame
	private val prism = if (lines == Lines.Prism) {
		LinearGradient(-1f, -1f, 1f, 1f, if (inverted) PRISM_INVERTED else PRISM, null, Shader.TileMode.CLAMP)
	} else {
		null
	}

	private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
		style = Paint.Style.STROKE
		strokeCap = Paint.Cap.BUTT
		strokeJoin = Paint.Join.MITER
		strokeMiter = 8f
		color = ink
		shader = prism
	}

	// Fainter lines are mixed towards the page rather than made see-through, so a faint line
	// crossing another leaves no brighter spot where they overlap.
	private val shades = Array(SHADES + 1) { i ->
		val k = i.toFloat() / SHADES
		LightingColorFilter(grey(k), if (inverted) grey(1 - k) else 0)
	}

	private fun shade(k: Float) = shades[(k * SHADES).toInt().coerceIn(0, SHADES)]

	// the trail: past frames, a ring of them, each with its time
	private val past = Array(if (trail) TRAIL_KEPT else 0) { Projection() }
	private val pastTime = LongArray(TRAIL_KEPT) { Long.MIN_VALUE }
	private var newest = -1

	/**
	 * One frame at [now] (ms): the page, then the cube at [pose], spun by [spin]. [sinceHit]
	 * is how long ago it hit the glass at [hitPose]; a ring spreads there for [RING_MS].
	 * With a [trail], the frames before fade out behind it.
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
		projectCube(pose, spin, cx, cy, edge, this.now, seeThrough)
		prism?.let {
			// the gradient spans the cube as it now appears, near or far
			val r = edge * 1.6f * DISTANCE / this.now.distance
			gradient.setScale(r, r)
			gradient.postTranslate(cx, cy)
			it.setLocalMatrix(gradient)
		}
		if (sinceHit != null && hitPose != null && sinceHit < RING_MS) {
			projectCube(hitPose, spin, cx, cy, edge, hit)
			ring(canvas, width, hit, sinceHit)
		}
		if (trail) trail(canvas, now)
		// nearer is thicker, as perspective makes it
		val width0 = line * DISTANCE / this.now.distance
		if (seeThrough) stroke(canvas, this.now, width0, shade(BACK_INK), behind = true)
		stroke(canvas, this.now, width0, null)
	}

	/**
	 * Strokes the edges of [p] as few joined lines as it can, the outline first as one closed
	 * line, so every corner on it is mitred. Lines inside start where an odd number of their
	 * edges meet and walk on while they can; one that ends at a corner ends flat, inside the
	 * outline or another line, where nothing of it shows. [behind]: the edges behind instead.
	 */
	private fun stroke(canvas: Canvas, p: Projection, width: Float, filter: LightingColorFilter?, behind: Boolean = false) {
		path.rewind()
		if (behind) {
			walk(p) { it == 0 }
		} else {
			walk(p) { it == 1 }
			walk(p) { it == 2 }
		}
		paint.strokeWidth = width
		paint.colorFilter = filter
		canvas.drawPath(path, paint)
		paint.colorFilter = null
	}

	/** Adds the edges whose seen-face count passes [kind] to [path], as joined lines. */
	private inline fun walk(p: Projection, kind: (Int) -> Boolean) {
		used.fill(false)
		degree.fill(0)
		for (e in 0 until p.count) if (kind(p.faces[e])) {
			degree[p.from[e]]++
			degree[p.to[e]]++
		}
		while (true) {
			var start = -1
			for (v in 0 until 8) if (degree[v] % 2 == 1) { start = v; break }
			if (start < 0) for (v in 0 until 8) if (degree[v] > 0) { start = v; break }
			if (start < 0) break
			path.moveTo(p.x[start], p.y[start])
			var at = start
			while (true) {
				var next = -1
				for (e in 0 until p.count) {
					if (used[e] || !kind(p.faces[e])) continue
					next = when (at) {
						p.from[e] -> p.to[e]
						p.to[e] -> p.from[e]
						else -> continue
					}
					used[e] = true
					break
				}
				if (next < 0) break
				degree[at]--
				degree[next]--
				if (next == start) {
					path.close()
					break
				}
				path.lineTo(p.x[next], p.y[next])
				at = next
			}
		}
	}

	/** Draws the kept frames, oldest and faintest first, thin; then keeps this one if a step has passed. */
	private fun trail(canvas: Canvas, now: Long) {
		for (step in TRAIL_KEPT - 1 downTo 0) {
			if (newest < 0) break
			val i = Math.floorMod(newest - step, TRAIL_KEPT)
			val age = now - pastTime[i]
			if (pastTime[i] == Long.MIN_VALUE || age !in 0 until TRAIL_MS) continue
			val fade = 1 - age.toFloat() / TRAIL_MS
			stroke(canvas, past[i], line, shade(TRAIL_INK * fade * fade))
		}
		if (newest < 0 || now - pastTime[newest] >= TRAIL_STEP_MS || now < pastTime[newest]) {
			newest = (newest + 1) % TRAIL_KEPT
			past[newest].copyFrom(this.now)
			pastTime[newest] = now
		}
	}

	/** A thin circle spreading from where the corner touched the glass, fading as it goes. */
	private fun ring(canvas: Canvas, width: Int, at: Projection, since: Long) {
		val t = since.toFloat() / RING_MS
		val spread = 1 - (1 - t) * (1 - t)
		val near = at.nearest()
		paint.strokeWidth = line
		paint.colorFilter = shade(1 - t)
		canvas.drawCircle(at.x[near], at.y[near], width * RING_SHARE * spread, paint)
		paint.colorFilter = null
	}
}

private fun grey(k: Float): Int {
	val v = (255 * k).toInt().coerceIn(0, 255)
	return 0xFF000000.toInt() or (v shl 16) or (v shl 8) or v
}

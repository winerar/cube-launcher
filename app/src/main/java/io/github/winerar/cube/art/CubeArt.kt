package io.github.winerar.cube.art

import android.graphics.Canvas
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

/**
 * Draws the cube for one theme. Holds its paint and buffers, so a frame allocates nothing
 * here; make a new one when the theme changes.
 */
class CubeArt(val lines: Lines, val inverted: Boolean, density: Float) {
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

	/** One frame: the page, then the cube at [pose], spun by [spin], centred in the box. */
	fun draw(canvas: Canvas, width: Int, height: Int, pose: Pose, spin: Float = 0f) {
		canvas.drawColor(page)
		val cx = width / 2f
		val cy = height * CENTRE_SHARE
		val edge = width * EDGE_SHARE
		prism?.let {
			// the gradient spans the cube as it now appears, near or far
			val r = edge * 1.6f * DISTANCE / pose.distance
			gradient.setScale(r, r)
			gradient.postTranslate(cx, cy)
			it.setLocalMatrix(gradient)
		}
		val n = cubeEdges(pose, spin, cx, cy, edge, edges)
		for (i in 0 until n) {
			val o = i * EDGE_FLOATS
			val depth = edges[o + 4]
			// nearer is thicker and stronger, as perspective and air make it
			paint.strokeWidth = line * DISTANCE / (pose.distance - depth)
			paint.alpha = (255 * inkAt(depth)).toInt()
			canvas.drawLine(edges[o], edges[o + 1], edges[o + 2], edges[o + 3], paint)
		}
	}
}

/** The share of ink an edge at [depth] keeps: [FAR_INK] at the back, all of it in front. */
fun inkAt(depth: Float): Float {
	val t = ((depth + 1.2f) / 2.4f).coerceIn(0f, 1f)
	return FAR_INK + (1 - FAR_INK) * t
}

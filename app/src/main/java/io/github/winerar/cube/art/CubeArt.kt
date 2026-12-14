package io.github.winerar.cube.art

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.ui.graphics.toArgb
import io.github.winerar.cube.ui.Ink
import io.github.winerar.cube.ui.Lines
import io.github.winerar.cube.ui.Lw
import io.github.winerar.cube.ui.PrismColors
import io.github.winerar.cube.ui.PrismColorsInverted
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// The cube as a picture, for the lock screen: still or turning. Plain android.graphics,
// so the wallpaper service draws it without Compose.

/** The cube's edge on screen, as a share of the screen's width: the drawing is about 40% wide. */
const val EDGE_SHARE = 0.23f

/** Where the cube's centre sits, as a share of the height: below the lock screen's clock. */
const val CENTRE_SHARE = 0.55f

/** The turn at which the cube is seen corner-on, as the app icon draws it. */
const val CORNER_ON = (PI / 4).toFloat()

/** Looking down on the cube at the isometric angle, so its top shows and the corner-on view is a hexagon. */
private val TILT = atan(1 / sqrt(2.0)).toFloat()

/** On screen an edge seen corner-on is this share of its real length. */
private val FORESHORTEN = sqrt(2f / 3f)

private val CORNERS = listOf(-1, 1).flatMap { x -> listOf(-1, 1).flatMap { y -> listOf(-1, 1).map { z -> listOf(x, y, z) } } }

/**
 * The cube's visible edges after turning it by [yaw] radians about the vertical axis,
 * centred at (cx, cy); [edge] is the on-screen length of an edge seen corner-on. An edge is
 * drawn when one of its two faces looks at the viewer, so the cube reads as solid.
 * Each line is x0, y0, x1, y1.
 */
fun cubeLines(yaw: Float, cx: Float, cy: Float, edge: Float): List<FloatArray> {
	val half = edge / FORESHORTEN / 2
	val cy0 = cos(yaw)
	val sy = sin(yaw)
	val ct = cos(TILT)
	val st = sin(TILT)
	// rotate a direction: yaw about y, then tilt about x; returns screen x, screen y (down), depth (to viewer)
	fun turn(x: Float, y: Float, z: Float): Triple<Float, Float, Float> {
		val x1 = x * cy0 + z * sy
		val z1 = -x * sy + z * cy0
		val y2 = y * ct - z1 * st
		val z2 = y * st + z1 * ct
		return Triple(x1, -y2, z2)
	}
	fun faceSeen(axis: Int, sign: Int): Boolean {
		val n = when (axis) {
			0 -> turn(sign.toFloat(), 0f, 0f)
			1 -> turn(0f, sign.toFloat(), 0f)
			else -> turn(0f, 0f, sign.toFloat())
		}
		return n.third > 1e-4f
	}
	val lines = mutableListOf<FloatArray>()
	// each edge once: from a corner, along each axis where it sits on the minus side
	for (a in CORNERS) for (along in 0..2) {
		if (a[along] > 0) continue
		val b = a.toMutableList().also { it[along] = 1 }
		// the two faces the edge lies on: the other two axes, on the sides the edge is on
		val sides = (0..2).filter { it != along }
		if (sides.none { axis -> faceSeen(axis, a[axis]) }) continue
		val p = turn(a[0] * half, a[1] * half, a[2] * half)
		val q = turn(b[0] * half, b[1] * half, b[2] * half)
		lines += floatArrayOf(cx + p.first, cy + p.second, cx + q.first, cy + q.second)
	}
	return lines
}

/** The paint of the cube's lines: the theme's ink, one dp thick, the prism laid across the cube's box. */
fun cubePaint(lines: Lines, inverted: Boolean, density: Float, cx: Float, cy: Float, edge: Float): Paint =
	Paint(Paint.ANTI_ALIAS_FLAG).apply {
		style = Paint.Style.STROKE
		strokeWidth = Lw.value * density
		strokeCap = Paint.Cap.SQUARE
		if (lines == Lines.Prism) {
			val colors = (if (inverted) PrismColorsInverted else PrismColors).map { it.toArgb() }.toIntArray()
			shader = LinearGradient(cx - edge, cy - edge, cx + edge, cy + edge, colors, null, Shader.TileMode.CLAMP)
		} else {
			color = (if (inverted) Ink.bg else Ink.fg).toArgb()
		}
	}

/** The page colour behind the cube. */
fun pageColor(inverted: Boolean): Int = (if (inverted) Ink.fg else Ink.bg).toArgb()

/** Draws one frame: the page, and the cube turned by [yaw]. */
fun drawCube(canvas: Canvas, width: Int, height: Int, yaw: Float, paint: Paint, page: Int) {
	canvas.drawColor(page)
	cubeLines(yaw, width / 2f, height * CENTRE_SHARE, width * EDGE_SHARE).forEach {
		canvas.drawLine(it[0], it[1], it[2], it[3], paint)
	}
}

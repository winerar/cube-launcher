package io.github.winerar.cube.art

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// The cube in space: how it is turned and how far away it is, and what the eye then sees.
// Plain arithmetic on float arrays, no Android types, so it is tested on the JVM and costs
// nothing per frame: one frame is eight corners and twelve edges.

private const val TAU = 2 * PI

/** The turn at which the cube is seen corner-on, as the app icon draws it. */
const val CORNER_ON = (PI / 4).toFloat()

/** Looking down on the cube at the isometric angle: corner-on, it is a hexagon. */
val TILT = atan(1 / sqrt(2.0)).toFloat()

/**
 * How far the eye is from the cube's centre, in half-edges, at rest. Six is a cube held at
 * arm's length: its near edges a little longer than its far ones, as a real one looks.
 */
const val DISTANCE = 6f

/**
 * How the cube is turned and how far it is. Turns are radians: [pitch] about the screen's
 * horizontal axis, [yaw] about the cube's vertical one, [roll] about its depth; applied
 * roll first, then yaw, then pitch.
 */
data class Pose(val pitch: Float, val yaw: Float, val roll: Float, val distance: Float)

/** Corner-on and at rest: the app icon, and the still lock screen. */
val ICON_POSE = Pose(TILT, CORNER_ON, 0f, DISTANCE)

/**
 * Where the drifting cube is [ms] after it started. Each turn has its own steady speed
 * plus a slow sway, with periods that share no factor, so the motion never repeats in a
 * way the eye can catch and reads as random; yet it is a smooth function of time, so it
 * never jumps, and the same moment always gives the same pose. The distance breathes
 * between about two thirds and four thirds of [DISTANCE]: the cube comes near and goes.
 */
fun driftAt(ms: Long): Pose {
	val t = ms / 1000.0
	fun wave(period: Double) = sin(TAU * t / period)
	return Pose(
		pitch = (TILT + TAU * t / 157 + 0.45 * wave(43.0)).toFloat(),
		yaw = (CORNER_ON + TAU * t / 61 + 0.5 * wave(37.0)).toFloat(),
		roll = (TAU * t / 229 + 0.3 * wave(53.0)).toFloat(),
		distance = (DISTANCE * (1 + 0.24 * wave(31.0) + 0.09 * wave(13.0))).toFloat(),
	)
}

/** Floats per edge in [cubeEdges]'s output: x0, y0, x1, y1, then the edge's depth. */
const val EDGE_FLOATS = 5

/** Room for every edge a frame can draw. */
fun edgeBuffer() = FloatArray(12 * EDGE_FLOATS)

/** On screen an edge seen corner-on, at rest, is this share of its real length. */
private val FORESHORTEN = sqrt(2f / 3f)

/** The corners, ±1 on each axis: index bits are x, y, z. */
private fun corner(i: Int, axis: Int) = if (i shr (2 - axis) and 1 == 1) 1f else -1f

/**
 * Turns the cube by [pose], then by [spin] more about the screen's vertical axis (the
 * home screens' scroll and taps), and projects it in perspective around (cx, cy). [edge]
 * is the on-screen length of an edge seen corner-on at [DISTANCE].
 *
 * Writes the edges the eye sees into [out], [EDGE_FLOATS] floats each, and returns how
 * many. An edge is seen when one of its two faces turns towards the eye, so the cube reads
 * as solid. Depth is the edge's middle towards the eye, in half-edges: −√2 to √2.
 */
fun cubeEdges(pose: Pose, spin: Float, cx: Float, cy: Float, edge: Float, out: FloatArray): Int {
	val m = rotation(pose, spin)
	// the corners turned: x, y, z each, y up and z towards the eye
	val p = FloatArray(24)
	for (i in 0 until 8) {
		val x = corner(i, 0)
		val y = corner(i, 1)
		val z = corner(i, 2)
		for (r in 0..2) p[i * 3 + r] = m[r * 3] * x + m[r * 3 + 1] * y + m[r * 3 + 2] * z
	}
	val d = pose.distance
	val focal = DISTANCE * edge / FORESHORTEN / 2
	// a face, the side of the cube on axis a at sign s, is seen when the eye is in front of
	// its plane: its turned normal n has n·(eye − centre) > 0, that is n.z·d > 1
	fun seen(axis: Int, sign: Float) = sign * m[6 + axis] * d > 1f
	var n = 0
	for (a in 0 until 8) for (along in 0..2) {
		if (corner(a, along) > 0) continue
		val b = a or (1 shl (2 - along))
		val sides = (0..2).filter { it != along }
		if (sides.none { seen(it, corner(a, it)) }) continue
		val o = n * EDGE_FLOATS
		project(p, a, d, focal, cx, cy, out, o)
		project(p, b, d, focal, cx, cy, out, o + 2)
		out[o + 4] = (p[a * 3 + 2] + p[b * 3 + 2]) / 2
		n++
	}
	return n
}

private fun project(p: FloatArray, i: Int, d: Float, focal: Float, cx: Float, cy: Float, out: FloatArray, o: Int) {
	val s = focal / (d - p[i * 3 + 2])
	out[o] = cx + p[i * 3] * s
	out[o + 1] = cy - p[i * 3 + 1] * s
}

/** The rotation spin·pitch·yaw·roll as a row-major 3×3 matrix. */
internal fun rotation(pose: Pose, spin: Float): FloatArray {
	val roll = floatArrayOf(cos(pose.roll), -sin(pose.roll), 0f, sin(pose.roll), cos(pose.roll), 0f, 0f, 0f, 1f)
	val yaw = aboutY(pose.yaw)
	val pitch = floatArrayOf(1f, 0f, 0f, 0f, cos(pose.pitch), -sin(pose.pitch), 0f, sin(pose.pitch), cos(pose.pitch))
	return times(aboutY(spin), times(pitch, times(yaw, roll)))
}

private fun aboutY(a: Float) = floatArrayOf(cos(a), 0f, sin(a), 0f, 1f, 0f, -sin(a), 0f, cos(a))

private fun times(a: FloatArray, b: FloatArray) = FloatArray(9) { k ->
	val r = k / 3
	val c = k % 3
	a[r * 3] * b[c] + a[r * 3 + 1] * b[3 + c] + a[r * 3 + 2] * b[6 + c]
}

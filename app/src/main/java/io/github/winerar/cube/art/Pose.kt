package io.github.winerar.cube.art

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

// The cube in space: how it is turned and how far it is, and what the eye then sees.
// Plain arithmetic on float arrays, no Android types, so it is tested on the JVM and costs
// next to nothing per frame: eight corners and twelve edges.

private const val TAU = 2 * PI

/** The turn at which the cube is seen corner-on, as the app icon draws it. */
const val CORNER_ON = (PI / 4).toFloat()

/** Looking down on the cube at the isometric angle: corner-on, it is a hexagon. */
val TILT = atan(1 / sqrt(2.0)).toFloat()

/**
 * How far the eye is from the cube's centre at rest, in half-edges. Six is a cube held at
 * arm's length: its near edges a little longer than its far ones, as a real one looks.
 */
const val DISTANCE = 6f

/**
 * The screen's glass, as a distance from the eye in half-edges. The cube's nearest point
 * comes no closer: there it hits the glass and flies back. At 2.1 the cube, touching it,
 * fills nearly the width of the screen.
 */
const val GLASS = 2.1f

/** The time from one hit on the glass to the next, in ms. */
const val BOUNCE_MS = 11_000L

/** The highest the cube flies back from the glass, in half-edges; each bounce 70–100% of it. */
private const val LIFT = 5.2f

/** A hit kicks the cube's turn by this much (radians), settling within about a second. */
private const val KICK_YAW = 0.3
private const val KICK_PITCH = 0.18
private const val KICK_SETTLE_MS = 350.0

/**
 * How the cube is turned and how far it is. Turns are radians: [pitch] about the screen's
 * horizontal axis, [yaw] about the cube's vertical one, [roll] about its depth; applied
 * roll first, then yaw, then pitch. [gap] is the space between the cube's nearest point and
 * the glass, in half-edges: 0 is the moment of a hit.
 */
data class Pose(val pitch: Float, val yaw: Float, val roll: Float, val gap: Float)

/** How the cube comes and goes: it stays at arm's length, floats near and far, or bounces off the glass. */
enum class Depth { Still, Float, Bounce }

/** The motions that run on their own; each is a setting. */
data class Motion(val turning: Boolean = true, val depth: Depth = Depth.Bounce)

/** Corner-on and at rest, [DISTANCE] away: the app icon, and the still lock screen. */
val ICON_POSE = Pose(TILT, CORNER_ON, 0f, DISTANCE - GLASS - sqrt(3f))

/** Which bounce [ms] falls in (0 before the first hit) and how long after the hit it is. */
private fun bounce(ms: Long): Pair<Long, Long> {
	// starting halfway through a bounce: far from the glass, not on it
	val t = ms + BOUNCE_MS / 2
	return t / BOUNCE_MS to t % BOUNCE_MS
}

/** A fixed number in 0..1 for each bounce, so heights differ but the same bounce is always alike. */
private fun noise(n: Long): Double {
	val x = sin(n * 12.9898) * 43758.5453
	return x - floor(x)
}

/** The gap at [ms]: a falling body's arc, fast into the glass and out, slow at the top. */
fun gapAt(ms: Long): Float {
	val (n, since) = bounce(ms)
	val u = since.toDouble() / BOUNCE_MS
	val height = LIFT * (0.7 + 0.3 * noise(n))
	return (height * 4 * u * (1 - u)).toFloat()
}

/** How long ago the cube last hit the glass, in ms; null before the first hit. */
fun sinceHit(ms: Long): Long? {
	val (n, since) = bounce(ms)
	return if (n > 0) since else null
}

/**
 * Where the cube is [ms] after it started, with the [motion]s that are on. Turning, each
 * turn has its own steady speed plus a slow sway, with periods that share no factor, so the
 * motion never repeats in a way the eye can catch. Bouncing, it falls towards the glass,
 * hits it and flies back; each hit kicks its turn, alternately one way and the other. A smooth function of time between
 * hits, so it never jumps, and the same moment always gives the same pose.
 */
fun driftAt(ms: Long, motion: Motion = Motion()): Pose {
	val t = ms / 1000.0
	fun wave(period: Double) = sin(TAU * t / period)
	val bouncing = motion.depth == Depth.Bounce
	val (hits, since) = if (bouncing) bounce(ms) else 0L to 0L
	// every hit but the last has settled; the last is still settling
	val settling = if (hits > 0) 1 - exp(-since / KICK_SETTLE_MS) else 0.0
	// hit k kicks back (−1) when k is a multiple of [period], forward (+1) otherwise
	fun kicks(size: Double, period: Long): Double {
		if (hits == 0L) return 0.0
		val settled = hits - 1 - 2 * ((hits - 1) / period)
		val last = if (hits % period == 0L) -1 else 1
		return size * (settled + last * settling)
	}
	val turn = if (motion.turning) 1.0 else 0.0
	return Pose(
		pitch = (TILT + turn * (TAU * t / 157 + 0.45 * wave(43.0)) + kicks(KICK_PITCH, 3)).toFloat(),
		yaw = (CORNER_ON + turn * (TAU * t / 61 + 0.5 * wave(37.0)) + kicks(KICK_YAW, 2)).toFloat(),
		roll = (turn * (TAU * t / 229 + 0.3 * wave(53.0))).toFloat(),
		gap = when (motion.depth) {
			Depth.Still -> ICON_POSE.gap
			// near and far, smoothly: about two thirds to four thirds of the distance at rest
			Depth.Float -> (ICON_POSE.gap + DISTANCE * (0.24 * wave(31.0) + 0.09 * wave(13.0))).toFloat()
			Depth.Bounce -> gapAt(ms)
		},
	)
}

/** On screen an edge seen corner-on, at rest, is this share of its real length. */
private val FORESHORTEN = sqrt(2f / 3f)

/** The corners, ±1 on each axis: index bits are x, y, z. */
private fun corner(i: Int, axis: Int) = if (i shr (2 - axis) and 1 == 1) 1f else -1f

/** How far the cube's nearest point reaches towards the eye from its centre. */
private fun reach(m: FloatArray) = abs(m[6]) + abs(m[7]) + abs(m[8])

/** The eye's distance from the cube's centre for [pose], turned by [spin]. */
fun distanceOf(pose: Pose, spin: Float): Float = GLASS + pose.gap + reach(rotation(pose, spin))

/**
 * The cube as the eye sees it: its eight corners on screen with their depth, and the edges
 * to draw between them. Filled by [projectCube]; made once and reused, frame after frame.
 */
class Projection {
	/** Corners on screen, and how far each is towards the eye, in half-edges. */
	val x = FloatArray(8)
	val y = FloatArray(8)
	val z = FloatArray(8)

	/**
	 * The edges, as pairs of corners, and how many of each edge's two faces the eye sees:
	 * 0 behind (seen only through glass), 1 on the outline, 2 inside it.
	 */
	val from = IntArray(12)
	val to = IntArray(12)
	val faces = IntArray(12)
	var count = 0

	/** The eye's distance from the centre. */
	var distance = 0f

	/** The corner nearest the eye: the one that touches the glass. */
	fun nearest(): Int {
		var near = 0
		for (i in 1 until 8) if (z[i] > z[near]) near = i
		return near
	}

	fun copyFrom(o: Projection) {
		o.x.copyInto(x)
		o.y.copyInto(y)
		o.z.copyInto(z)
		o.from.copyInto(from)
		o.to.copyInto(to)
		o.faces.copyInto(faces)
		count = o.count
		distance = o.distance
	}
}

/**
 * Turns the cube by [pose], then by [spin] more about the screen's vertical axis (the home
 * screens' scroll and taps), and projects it in perspective around (cx, cy) into [out].
 * [edge] is the on-screen length of an edge seen corner-on at [DISTANCE].
 *
 * An edge is drawn when one of its two faces turns towards the eye, so the cube reads as
 * solid; [seeThrough], the edges behind are kept too, as through glass.
 */
fun projectCube(pose: Pose, spin: Float, cx: Float, cy: Float, edge: Float, out: Projection, seeThrough: Boolean = false) {
	val m = rotation(pose, spin)
	val d = GLASS + pose.gap + reach(m)
	val focal = focal(edge)
	for (i in 0 until 8) {
		val cx0 = corner(i, 0)
		val cy0 = corner(i, 1)
		val cz0 = corner(i, 2)
		val x = m[0] * cx0 + m[1] * cy0 + m[2] * cz0
		val y = m[3] * cx0 + m[4] * cy0 + m[5] * cz0
		val z = m[6] * cx0 + m[7] * cy0 + m[8] * cz0
		val s = focal / (d - z)
		out.x[i] = cx + x * s
		out.y[i] = cy - y * s
		out.z[i] = z
	}
	// a face, the side of the cube on axis a at sign s, is seen when the eye is in front of
	// its plane: its turned normal n has n·(eye − centre) > 0, that is n.z·d > 1
	fun seen(axis: Int, sign: Float) = sign * m[6 + axis] * d > 1f
	var n = 0
	for (a in 0 until 8) for (along in 0..2) {
		if (corner(a, along) > 0) continue
		val s1 = (along + 1) % 3
		val s2 = (along + 2) % 3
		val faces = (if (seen(s1, corner(a, s1))) 1 else 0) + (if (seen(s2, corner(a, s2))) 1 else 0)
		if (faces == 0 && !seeThrough) continue
		out.from[n] = a
		out.to[n] = a or (1 shl (2 - along))
		out.faces[n] = faces
		n++
	}
	out.count = n
	out.distance = d
}

private fun focal(edge: Float) = DISTANCE * edge / FORESHORTEN / 2

/** The rotation spin·pitch·yaw·roll as a row-major 3×3 matrix. */
internal fun rotation(pose: Pose, spin: Float): FloatArray {
	val roll = floatArrayOf(cos(pose.roll), -sin(pose.roll), 0f, sin(pose.roll), cos(pose.roll), 0f, 0f, 0f, 1f)
	val pitch = floatArrayOf(1f, 0f, 0f, 0f, cos(pose.pitch), -sin(pose.pitch), 0f, sin(pose.pitch), cos(pose.pitch))
	return times(aboutY(spin), times(pitch, times(aboutY(pose.yaw), roll)))
}

private fun aboutY(a: Float) = floatArrayOf(cos(a), 0f, sin(a), 0f, 1f, 0f, -sin(a), 0f, cos(a))

private fun times(a: FloatArray, b: FloatArray) = FloatArray(9) { k ->
	val r = k / 3
	val c = k % 3
	a[r * 3] * b[c] + a[r * 3 + 1] * b[3 + c] + a[r * 3 + 2] * b[6 + c]
}

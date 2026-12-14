package io.github.winerar.cube.art

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

/** The cube's geometry: what is seen, in perspective, and how it drifts. Plain JVM. */
class PoseTest {
	private val w = 1179f
	private val h = 2619f
	private val edge = w * EDGE_SHARE
	private val out = edgeBuffer()

	private fun edges(pose: Pose, spin: Float = 0f): List<FloatArray> {
		val n = cubeEdges(pose, spin, w / 2, h * CENTRE_SHARE, edge, out)
		return List(n) { out.copyOfRange(it * EDGE_FLOATS, (it + 1) * EDGE_FLOATS) }
	}

	private fun length(e: FloatArray) = hypot(e[2] - e[0], e[3] - e[1])

	@Test
	fun cornerOnItIsTheAppIcon() {
		// the hexagon and the three edges that meet at the near corner
		val e = edges(ICON_POSE)
		assertEquals(9, e.size)
		// in perspective the near edges are longer than the far ones, but not by much
		val lengths = e.map(::length)
		assertTrue(lengths.min() > edge * 0.8f)
		assertTrue(lengths.max() < edge * 1.35f)
	}

	@Test
	fun nearerEdgesLookLonger() {
		val e = edges(ICON_POSE).sortedBy { it[4] }
		assertTrue(length(e.last()) > length(e.first()))
	}

	@Test
	fun faceOnOnlyTheFrontShows() {
		// looking straight at a face from far away: its four edges
		assertEquals(4, edges(Pose(0f, 0f, 0f, 1000f)).size)
	}

	@Test
	fun closeUpTheEyeSeesLess() {
		// from far, the top shows a sliver past the face; close up, the eye is below its plane
		assertEquals(7, edges(Pose(0.05f, 0f, 0f, 1000f)).size)
		assertEquals(4, edges(Pose(0.05f, 0f, 0f, 3f)).size)
	}

	@Test
	fun driftingItStaysOnScreenAndSolid() {
		// a quarter of an hour, every 1.5 s
		for (s in 0 until 600) {
			val pose = driftAt(s * 1500L)
			val e = edges(pose)
			assertTrue("${e.size} edges at $s", e.size in 4..9)
			val xs = e.flatMap { listOf(it[0], it[2]) }
			val ys = e.flatMap { listOf(it[1], it[3]) }
			assertTrue(xs.min() > w * 0.08f && xs.max() < w * 0.92f)
			assertTrue(ys.min() > h * 0.3f && ys.max() < h * 0.8f)
			assertTrue(pose.distance in DISTANCE * 0.6f..DISTANCE * 1.4f)
		}
	}

	@Test
	fun itComesNearAndGoes() {
		val distances = (0 until 600).map { driftAt(it * 500L).distance }
		assertTrue(distances.min() < DISTANCE * 0.8f)
		assertTrue(distances.max() > DISTANCE * 1.2f)
	}

	@Test
	fun driftIsSmooth() {
		// 1/60 s apart, nothing jumps more than a degree
		for (s in 0 until 1000) {
			val a = driftAt(s * 997L)
			val b = driftAt(s * 997L + 16)
			for ((x, y) in listOf(a.pitch to b.pitch, a.yaw to b.yaw, a.roll to b.roll)) assertTrue(abs(y - x) < 0.0175f)
			assertTrue(abs(b.distance - a.distance) < 0.01f)
		}
	}

	@Test
	fun itStartsCornerOn() {
		val p = driftAt(0)
		assertEquals(ICON_POSE.pitch, p.pitch, 1e-6f)
		assertEquals(ICON_POSE.yaw, p.yaw, 1e-6f)
		assertEquals(0f, p.roll, 1e-6f)
	}

	@Test
	fun farEdgesAreFainter() {
		assertEquals(1f, inkAt(1.4f), 1e-6f)
		assertTrue(inkAt(-1.4f) < 0.35f)
		assertTrue(inkAt(0f) in 0.5f..0.8f)
	}
}

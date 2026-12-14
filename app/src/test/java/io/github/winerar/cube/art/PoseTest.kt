package io.github.winerar.cube.art

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

/** The cube's geometry: what is seen, in perspective, and how it drifts. Plain JVM. */
class PoseTest {
	private val w = 1179f
	private val h = 2619f
	private val edge = w * EDGE_SHARE
	private val out = Projection()

	/** The edges drawn, each as x0, y0, x1, y1 and its middle's depth. */
	private fun edges(pose: Pose, spin: Float = 0f, seeThrough: Boolean = false): List<FloatArray> {
		projectCube(pose, spin, w / 2, h * CENTRE_SHARE, edge, out, seeThrough)
		return List(out.count) {
			val a = out.from[it]
			val b = out.to[it]
			floatArrayOf(out.x[a], out.y[a], out.x[b], out.y[b], (out.z[a] + out.z[b]) / 2)
		}
	}

	private fun length(e: FloatArray) = hypot(e[2] - e[0], e[3] - e[1])

	@Test
	fun cornerOnItIsTheAppIcon() {
		// the hexagon and the three edges that meet at the near corner, at arm's length
		val e = edges(ICON_POSE)
		assertEquals(9, e.size)
		assertEquals(DISTANCE, distanceOf(ICON_POSE, 0f), 1e-4f)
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
		assertEquals(4, edges(Pose(0f, 0f, 0f, 1000f)).size)
	}

	@Test
	fun closeUpTheEyeSeesLess() {
		// from far, the top shows a sliver past the face; against the glass, the eye is below its plane
		assertEquals(7, edges(Pose(0.05f, 0f, 0f, 1000f)).size)
		assertEquals(4, edges(Pose(0.05f, 0f, 0f, 0f)).size)
	}

	@Test
	fun itHitsTheGlassAndFliesBack() {
		assertNull(sinceHit(BOUNCE_MS / 2 - 1))
		for (k in 1..20) {
			val hit = k * BOUNCE_MS - BOUNCE_MS / 2
			assertEquals(0f, gapAt(hit), 1e-6f)
			assertEquals(0L, sinceHit(hit))
			// falling in before, flying out after
			assertTrue(gapAt(hit - 200) > 0.05f && gapAt(hit + 200) > 0.05f)
			// slow at the top, halfway between hits
			val top = hit + BOUNCE_MS / 2
			assertTrue(gapAt(top) > 3.5f)
			assertTrue(abs(gapAt(top + 200) - gapAt(top)) < 0.02f)
		}
	}

	@Test
	fun itNeverPassesTheGlass() {
		for (s in 0 until 4000) assertTrue(gapAt(s * 97L) >= 0f)
	}

	@Test
	fun driftingItStaysCentredAndSolid() {
		// a quarter of an hour, every 1.5 s, and every hit
		val times = (0 until 600).map { it * 1500L } + (1..80).map { it * BOUNCE_MS - BOUNCE_MS / 2 }
		for (ms in times) {
			val pose = driftAt(ms)
			val e = edges(pose)
			assertTrue("${e.size} edges at $ms", e.size in 4..9)
			val xs = e.flatMap { listOf(it[0], it[2]) }
			val ys = e.flatMap { listOf(it[1], it[3]) }
			assertEquals(w / 2, (xs.min() + xs.max()) / 2, w * 0.2f)
			// against the glass it fills most of the width, and may just touch the sides
			assertTrue("${xs.min()}..${xs.max()} at $ms", xs.min() > -w * 0.05f && xs.max() < w * 1.05f)
			assertTrue(ys.min() > h * 0.2f && ys.max() < h * 0.9f)
		}
	}

	@Test
	fun itComesNearAndGoes() {
		val distances = (0 until 600).map { distanceOf(driftAt(it * 250L), 0f) }
		assertTrue(distances.min() < 4f)
		assertTrue(distances.max() > 7.5f)
	}

	@Test
	fun driftNeverJumps() {
		// 1/60 s apart, hits included, nothing moves more than three degrees or a sliver
		for (s in 0 until 3000) {
			val a = driftAt(s * 331L)
			val b = driftAt(s * 331L + 16)
			for ((x, y) in listOf(a.pitch to b.pitch, a.yaw to b.yaw, a.roll to b.roll)) assertTrue(abs(y - x) < 0.05f)
			assertTrue(abs(b.gap - a.gap) < 0.05f)
		}
	}

	@Test
	fun itStartsCornerOnAndFar() {
		val p = driftAt(0)
		assertEquals(ICON_POSE.pitch, p.pitch, 1e-6f)
		assertEquals(ICON_POSE.yaw, p.yaw, 1e-6f)
		assertEquals(0f, p.roll, 1e-6f)
		assertTrue(p.gap > 3f)
	}

	@Test
	fun seeThroughEveryEdgeShows() {
		val all = edges(ICON_POSE, seeThrough = true)
		assertEquals(12, all.size)
		// the three behind meet at the far corner; six make the outline, three are inside it
		assertEquals(3, (0 until out.count).count { out.faces[it] == 0 })
		assertEquals(6, (0 until out.count).count { out.faces[it] == 1 })
		assertEquals(3, (0 until out.count).count { out.faces[it] == 2 })
	}

	@Test
	fun eachMotionIsItsOwn() {
		val still = Motion(turning = false, depth = Depth.Still)
		assertEquals(ICON_POSE, driftAt(123_456, still))
		// turning alone: it turns, the distance stays
		val turning = Motion(turning = true, depth = Depth.Still)
		assertEquals(ICON_POSE.gap, driftAt(123_456, turning).gap, 0f)
		assertTrue(abs(driftAt(123_456, turning).yaw - ICON_POSE.yaw) > 0.1f)
		// floating alone: near and far, never against the glass, and no turn
		val float = Motion(turning = false, depth = Depth.Float)
		val gaps = (0 until 400).map { driftAt(it * 250L, float) }
		assertTrue(gaps.all { it.yaw == ICON_POSE.yaw && it.gap > 0.1f })
		assertTrue(gaps.maxOf { it.gap } - gaps.minOf { it.gap } > 2f)
		// bouncing without turning: only the hits' kicks turn it
		val bounce = Motion(turning = false, depth = Depth.Bounce)
		assertEquals(ICON_POSE.yaw, driftAt(BOUNCE_MS / 2 - 100, bounce).yaw, 1e-6f)
		assertTrue(driftAt(BOUNCE_MS / 2 + 2000, bounce).yaw != ICON_POSE.yaw)
	}

}

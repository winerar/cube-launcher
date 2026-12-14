package io.github.winerar.cube.cube

import org.junit.Assert.assertEquals
import org.junit.Test

class NavTest {
	private val home = at(FaceId.Home)
	private val opposite = mapOf(Dir.Up to Dir.Down, Dir.Down to Dir.Up, Dir.Left to Dir.Right, Dir.Right to Dir.Left)

	@Test
	fun homeNeighbours() {
		assertEquals(FaceId.Search, neighbour(home, Dir.Up))
		assertEquals(FaceId.Settings, neighbour(home, Dir.Down))
		assertEquals(FaceId.Apps, neighbour(home, Dir.Right))
		assertEquals(FaceId.Today, neighbour(home, Dir.Left))
	}

	@Test
	fun everyTurnUndoes() {
		for (face in FaceId.entries) for (d in Dir.entries) {
			val p = at(face)
			assertEquals(p, step(step(p, d), opposite.getValue(d)))
		}
	}

	@Test
	fun fourTurnsAreACircle() {
		for (d in Dir.entries) {
			var p = home
			repeat(4) { p = step(p, d) }
			assertEquals(home, p)
		}
	}

	@Test
	fun routesAreShort() {
		for (face in FaceId.entries) {
			val path = route(home, face)
			var p = home
			path.forEach { p = step(p, it) }
			assertEquals(face, p.face)
			assertEquals(if (face == FaceId.Home) 0 else if (face == FaceId.Notes) 2 else 1, path.size)
		}
	}
}

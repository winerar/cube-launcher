package io.github.winerar.cube.cube

// Navigation on the cube, ported from the site's src/cube/nav.ts. Each face has a fixed
// place in space; a position is the face in front plus the face on top of the screen.
// Turning rolls the whole cube, so a turn and the opposite one always lead back.

enum class FaceId { Home, Apps, Notes, Today, Search, Settings }

/** The edge of the screen a turn brings the next face from. */
enum class Dir { Up, Left, Right, Down }

/** Where you are: the face in front, and the face above it on screen. */
data class Pos(val face: FaceId, val top: FaceId)

private typealias Vec = Triple<Int, Int, Int>

/** Apps to the right of home, today to the left, notes behind; search on top, settings below. */
private val PLACE = mapOf(
	FaceId.Home to Vec(0, 0, 1),
	FaceId.Notes to Vec(0, 0, -1),
	FaceId.Apps to Vec(1, 0, 0),
	FaceId.Today to Vec(-1, 0, 0),
	FaceId.Search to Vec(0, 1, 0),
	FaceId.Settings to Vec(0, -1, 0),
)

private fun neg(v: Vec) = Vec(-v.first, -v.second, -v.third)
private fun cross(a: Vec, b: Vec) = Vec(
	a.second * b.third - a.third * b.second,
	a.third * b.first - a.first * b.third,
	a.first * b.second - a.second * b.first,
)
private fun faceAt(v: Vec): FaceId = PLACE.entries.first { it.value == v }.key

/** The face beyond the given edge of the screen. */
fun neighbour(p: Pos, dir: Dir): FaceId {
	val f = PLACE.getValue(p.face)
	val u = PLACE.getValue(p.top)
	val r = cross(u, f)
	return when (dir) {
		Dir.Up -> p.top
		Dir.Down -> faceAt(neg(u))
		Dir.Right -> faceAt(r)
		Dir.Left -> faceAt(neg(r))
	}
}

/** Rolls the cube so the face beyond `dir` comes to the front. */
fun step(p: Pos, dir: Dir): Pos {
	val next = neighbour(p, dir)
	return when (dir) {
		Dir.Up -> Pos(next, faceAt(neg(PLACE.getValue(p.face))))
		Dir.Down -> Pos(next, p.face)
		else -> Pos(next, p.top)
	}
}

/** How a face is held when you land on it directly: upright, as seen from home. */
fun at(face: FaceId): Pos = Pos(
	face,
	when (face) {
		FaceId.Search -> FaceId.Notes
		FaceId.Settings -> FaceId.Home
		else -> FaceId.Search
	},
)

/** Shortest sequence of turns from `from` to the face `to`. */
fun route(from: Pos, to: FaceId): List<Dir> {
	val queue = ArrayDeque(listOf(from to emptyList<Dir>()))
	val seen = mutableSetOf(from)
	while (queue.isNotEmpty()) {
		val (p, path) = queue.removeFirst()
		if (p.face == to) return path
		for (d in listOf(Dir.Right, Dir.Left, Dir.Up, Dir.Down)) {
			val n = step(p, d)
			if (seen.add(n)) queue.addLast(n to path + d)
		}
	}
	return emptyList()
}

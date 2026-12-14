package io.github.winerar.cube.data.media

import org.junit.Assert.assertEquals
import org.junit.Test

class PickTest {
	private fun c(playing: Boolean, title: Boolean = true) = Candidate(playing, title)

	@Test
	fun aPlayingSessionWins() {
		// paused podcast came last, music plays: show the music
		assertEquals(1, pick(listOf(c(false), c(true))))
	}

	@Test
	fun otherwiseTheMostRecentWithATitle() {
		assertEquals(0, pick(listOf(c(false), c(false))))
		assertEquals(1, pick(listOf(c(false, title = false), c(false))))
	}

	@Test
	fun playingWithoutATitleIsNotShown() {
		assertEquals(1, pick(listOf(c(true, title = false), c(false))))
		assertEquals(-1, pick(listOf(c(true, title = false))))
		assertEquals(-1, pick(emptyList()))
	}
}

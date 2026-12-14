package io.github.winerar.cube.wallpaper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The turns the home screens and taps give the cube. */
class SpinTest {
	@Test
	fun aQuarterTurnAPage() {
		// five pages: a step of a quarter of the offset
		assertEquals(0f, scrollSpin(0f, 0.25f), 1e-6f)
		assertEquals(-QUARTER, scrollSpin(0.25f, 0.25f), 1e-6f)
		assertEquals(-4 * QUARTER, scrollSpin(1f, 0.25f), 1e-5f)
	}

	@Test
	fun noPagesNoTurn() {
		assertEquals(0f, scrollSpin(0.5f, 0f), 0f)
		assertEquals(0f, scrollSpin(0.5f, -1f), 0f)
	}

	@Test
	fun aTapTurnsAQuarterAndStops() {
		val taps = TapSpin()
		assertFalse(taps.moving(0))
		assertEquals(0f, taps.at(0), 0f)
		taps.tap(1000)
		assertTrue(taps.moving(1000 + TAP_MS / 2))
		// fast at first: past halfway at half the time
		assertTrue(taps.at(1000 + TAP_MS / 2) > QUARTER / 2)
		assertEquals(QUARTER, taps.at(1000 + TAP_MS), 1e-6f)
		assertFalse(taps.moving(1000 + TAP_MS))
	}

	@Test
	fun aSecondTapAddsFromWhereItIs() {
		val taps = TapSpin()
		taps.tap(0)
		val mid = taps.at(TAP_MS / 2)
		taps.tap(TAP_MS / 2)
		assertEquals(mid, taps.at(TAP_MS / 2), 1e-6f)
		assertEquals(2 * QUARTER, taps.at(TAP_MS / 2 + TAP_MS), 1e-6f)
	}
}

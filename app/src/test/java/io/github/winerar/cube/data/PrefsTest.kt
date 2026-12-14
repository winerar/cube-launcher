package io.github.winerar.cube.data

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.winerar.cube.ui.Lines
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PrefsTest {
	private fun prefs() = Prefs(ApplicationProvider.getApplicationContext())

	@Test
	fun defaults() {
		val p = prefs()
		assertEquals(Lines.Prism, p.lines)
		assertEquals(false, p.inverted)
		assertEquals(IconSource.Filled, p.icons)
		assertEquals(emptyList<String>(), p.pinned)
	}

	@Test
	fun survivesARestart() {
		prefs().apply {
			lines = Lines.Mono
			inverted = true
			icons = IconSource.Outline
			togglePin("a")
			togglePin("b")
			togglePin("a")
		}
		val p = prefs()
		assertEquals(Lines.Mono, p.lines)
		assertEquals(true, p.inverted)
		assertEquals(IconSource.Outline, p.icons)
		assertEquals(listOf("b"), p.pinned)
	}
}

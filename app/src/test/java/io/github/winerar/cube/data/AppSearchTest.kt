package io.github.winerar.cube.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.winerar.cube.fakeApps
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppSearchTest {
	private val apps = fakeApps()
	private fun labels(q: String) = match(apps, q).map { it.label }

	@Test
	fun accentsAndCaseDoNotMatter() {
		assertEquals("camara", fold("Cámara"))
		assertEquals(listOf("cámara"), labels("CAMARA"))
	}

	@Test
	fun startsWithComesFirst() {
		// "mercado pago" and "monisto" start with m; "cámara" only contains it
		assertEquals(listOf("mercado pago", "monisto"), labels("m").take(2))
	}

	@Test
	fun everyWordMustMatch() {
		assertEquals(listOf("mercado pago"), labels("pago merc"))
		assertEquals(emptyList<String>(), labels("   "))
	}

	@Test
	fun initials() {
		assertEquals("c", initialOf("Cámara"))
		assertEquals("#", initialOf("2gis"))
		assertEquals("#", initialOf(""))
		assertEquals("#", byInitial(apps).keys.last())
		assertEquals("c", byInitial(apps).keys.first())
	}
}

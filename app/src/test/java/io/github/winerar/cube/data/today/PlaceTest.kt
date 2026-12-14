package io.github.winerar.cube.data.today

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlaceTest {
	private val palermo = Place("palermo", -34.58836, -58.43021)
	private val madrid = Place("madrid", 40.4168, -3.7038)

	@Test
	fun roundsToAboutAKilometre() {
		assertEquals(Place("palermo", -34.59, -58.43), palermo.rounded())
	}

	@Test
	fun sameSpotIgnoresNamesAndMetres() {
		assertTrue(palermo.sameSpot(Place("here", -34.5911, -58.4279)))
		assertFalse(palermo.sameSpot(madrid))
		assertFalse(palermo.sameSpot(null))
	}

	@Test
	fun storesAndReadsBack() {
		assertEquals(madrid, Place.decode(madrid.encode()))
		assertNull(Place.decode(null))
		assertNull(Place.decode("broken"))
		assertNull(Place.decode("x|north|south"))
	}

	@Test
	fun choosesThePhoneThenTheCityThenBuenosAires() {
		assertEquals(palermo, choosePlace(useDevice = true, device = palermo, city = madrid))
		assertEquals(madrid, choosePlace(useDevice = false, device = palermo, city = madrid))
		// location chosen but unknown (not allowed, no fix): the city
		assertEquals(madrid, choosePlace(useDevice = true, device = null, city = madrid))
		assertEquals(BUENOS_AIRES, choosePlace(useDevice = true, device = null, city = null))
	}

	@Test
	fun theRequestCarriesOnlyRoundedCoordinates() {
		val url = forecastUrl(palermo)
		assertTrue(url, url.contains("latitude=-34.59&longitude=-58.43"))
		assertTrue(url.contains("timezone=auto"))
		assertFalse(url.contains("palermo"))
	}

	@Test
	fun searchEncodesTheName() {
		assertTrue(searchUrl(" são paulo ", "es").endsWith("&language=es&name=s%C3%A3o+paulo"))
	}

	@Test
	fun parsesCities() {
		val json = """
			{"results":[
			 {"name":"Córdoba","latitude":-31.4135,"longitude":-64.18105,"country":"Argentina","admin1":"Córdoba"},
			 {"name":"Córdoba","latitude":37.89155,"longitude":-4.77275,"country":"Spain","admin1":"Andalusia"}
			]}
		""".trimIndent()
		assertEquals(
			listOf(Place("Córdoba, Argentina", -31.41, -64.18), Place("Córdoba, Andalusia, Spain", 37.89, -4.77)),
			parseCities(json),
		)
		assertEquals(emptyList<Place>(), parseCities("""{"generationtime_ms":0.5}"""))
	}
}

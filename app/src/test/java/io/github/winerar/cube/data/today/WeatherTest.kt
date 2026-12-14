package io.github.winerar.cube.data.today

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime

/** Open-Meteo's answer, trimmed to what we ask for. */
val SAMPLE = """
{"latitude":-34.6,"longitude":-58.375,"timezone":"America/Argentina/Buenos_Aires",
 "current":{"time":"2026-12-14T21:45","interval":900,"temperature_2m":24.6,"weather_code":2,"wind_speed_10m":12.4},
 "daily":{"time":["2026-12-14","2026-12-15","2026-12-16"],
  "weather_code":[2,61,95],
  "temperature_2m_max":[28.1,25.0,22.4],
  "temperature_2m_min":[18.4,17.9,16.0],
  "precipitation_probability_max":[5,80,null]}}
""".trimIndent()

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class WeatherTest {
	private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

	@Before
	fun clean() {
		File(context.filesDir, "weather.json").delete()
	}

	@Test
	fun parsesTheForecast() {
		val f = parseForecast(SAMPLE, BUENOS_AIRES)
		assertEquals(BUENOS_AIRES, f.place)
		assertEquals(LocalDateTime.of(2026, 12, 14, 21, 45), f.time)
		assertEquals(25, f.temperature)
		assertEquals(Sky.Cloudy, f.sky)
		assertEquals(12, f.wind)
		assertEquals(
			listOf(
				Day(LocalDate.of(2026, 12, 14), Sky.Cloudy, 18, 28, 5),
				Day(LocalDate.of(2026, 12, 15), Sky.Rain, 18, 25, 80),
				Day(LocalDate.of(2026, 12, 16), Sky.Storm, 16, 22, 0),
			),
			f.days,
		)
	}

	@Test
	fun everyCodeHasASky() {
		assertEquals(Sky.Clear, skyOf(0))
		assertEquals(Sky.Fog, skyOf(48))
		assertEquals(Sky.Drizzle, skyOf(55))
		assertEquals(Sky.Snow, skyOf(86))
		assertEquals(Sky.Showers, skyOf(81))
		assertEquals(Sky.Storm, skyOf(99))
		assertEquals(Sky.Cloudy, skyOf(1234))
	}

	@Test
	fun fetchesOnceThenUsesTheCache() = runTest {
		var now = 1_000_000_000L
		val urls = mutableListOf<String>()
		val io = StandardTestDispatcher(testScheduler)
		fun repo() = WeatherRepository(context, this, { urls += it; SAMPLE }, { now }, 30 * 60_000L, io)

		val first = repo()
		first.refresh(BUENOS_AIRES)
		advanceUntilIdle()
		assertEquals(1, urls.size)
		assertEquals(25, first.forecast.value?.temperature)

		// a new process ten minutes later: the cached copy at once, and no request
		now += 10 * 60_000L
		val second = repo()
		second.showCached()
		advanceUntilIdle()
		assertEquals(BUENOS_AIRES, second.forecast.value?.place)
		second.refresh(BUENOS_AIRES)
		advanceUntilIdle()
		assertEquals(1, urls.size)

		// the same spot under a new name (the geocoder answered): renamed, no request
		second.refresh(BUENOS_AIRES.copy(name = "san nicolás", lat = -34.6111))
		advanceUntilIdle()
		assertEquals(1, urls.size)
		assertEquals("san nicolás", second.forecast.value?.place?.name)

		// somewhere else: asks at once, however fresh the copy
		val madrid = Place("madrid", 40.42, -3.7)
		second.refresh(madrid)
		advanceUntilIdle()
		assertEquals(2, urls.size)
		assertEquals(madrid, second.forecast.value?.place)

		// half an hour later it asks again
		now += 30 * 60_000L
		second.refresh(madrid)
		advanceUntilIdle()
		assertEquals(3, urls.size)
	}

	@Test
	fun aBadAnswerIsNotCached() = runTest {
		val io = StandardTestDispatcher(testScheduler)
		val repo = WeatherRepository(context, this, { "<html>oops</html>" }, { 0L }, 1L, io)
		repo.refresh(BUENOS_AIRES)
		advanceUntilIdle()
		assertNull(repo.forecast.value)
		assertEquals(false, File(context.filesDir, "weather.json").exists())
	}

	@Test
	fun searchIsEmptyOffline() = runTest {
		val io = StandardTestDispatcher(testScheduler)
		val repo = WeatherRepository(context, this, { error("offline") }, { 0L }, 1L, io)
		assertEquals(emptyList<Place>(), repo.search("lima", "es"))
		assertEquals(emptyList<Place>(), repo.search("  ", "es"))
	}
}

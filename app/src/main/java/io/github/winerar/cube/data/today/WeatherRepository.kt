package io.github.winerar.cube.data.today

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * The forecast, cached in a file with the place it is for, so the face shows the last one
 * at once, offline too. Fetched only when the today face is opened, and only when the copy
 * is older than [maxAgeMs] or was for another place: no background work, no polling.
 * HttpURLConnection, because two GETs need no library.
 */
class WeatherRepository(
	context: Context,
	private val scope: CoroutineScope,
	private val get: suspend (url: String) -> String = ::httpGet,
	private val clock: () -> Long = System::currentTimeMillis,
	private val maxAgeMs: Long = 30 * 60 * 1000L,
	private val io: CoroutineDispatcher = Dispatchers.IO,
) {
	private val cache = File(context.filesDir, "weather.json")
	private val _forecast = MutableStateFlow<Forecast?>(null)
	val forecast: StateFlow<Forecast?> = _forecast.asStateFlow()
	private val lock = Mutex()

	/** Shows the cached forecast, if nothing is shown yet. */
	fun showCached() {
		if (_forecast.value != null) return
		scope.launch(io) {
			lock.withLock {
				if (_forecast.value == null) _forecast.value = runCatching { readCache() }.getOrNull()
			}
		}
	}

	/** Shows the cached forecast, then fetches one for [place] if the copy is stale or elsewhere. */
	fun refresh(place: Place) {
		scope.launch(io) {
			lock.withLock {
				if (_forecast.value == null) _forecast.value = runCatching { readCache() }.getOrNull()
				val cached = _forecast.value
				val fresh = cache.exists() && clock() - cache.lastModified() < maxAgeMs
				if (fresh && place.sameSpot(cached?.place)) {
					// a new name for the same spot (the geocoder answered) needs no request
					if (cached?.place?.name != place.name) _forecast.value = cached?.copy(place = place)
					return@withLock
				}
				runCatching {
					val json = get(forecastUrl(place))
					_forecast.value = parseForecast(json, place) // only cache what parses
					cache.writeText(JSONObject().put("place", place.encode()).put("data", JSONObject(json)).toString())
					cache.setLastModified(clock())
				}
			}
		}
	}

	/** Cities matching [query]; empty when offline or nothing matches. */
	suspend fun search(query: String, language: String): List<Place> = withContext(io) {
		if (query.isBlank()) return@withContext emptyList()
		runCatching { parseCities(get(searchUrl(query, language))) }.getOrDefault(emptyList())
	}

	private fun readCache(): Forecast? {
		if (!cache.exists()) return null
		val root = JSONObject(cache.readText())
		val place = Place.decode(root.getString("place")) ?: return null
		return parseForecast(root.getJSONObject("data").toString(), place)
	}
}

private fun httpGet(url: String): String {
	val c = URL(url).openConnection() as HttpURLConnection
	c.connectTimeout = 10_000
	c.readTimeout = 10_000
	return try {
		check(c.responseCode == 200) { "http ${c.responseCode}" }
		c.inputStream.use { it.reader().readText() }
	} finally {
		c.disconnect()
	}
}

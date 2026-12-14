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
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * The forecast, cached in a file so the face shows the last one at once, offline too.
 * Fetched only when the today face is opened and the copy is older than [maxAgeMs]:
 * no background work, no polling. HttpURLConnection, because one GET needs no library.
 */
class WeatherRepository(
	context: Context,
	private val scope: CoroutineScope,
	private val fetch: suspend () -> String = ::download,
	private val clock: () -> Long = System::currentTimeMillis,
	private val maxAgeMs: Long = 30 * 60 * 1000L,
	private val io: CoroutineDispatcher = Dispatchers.IO,
) {
	private val cache = File(context.filesDir, "weather.json")
	private val _forecast = MutableStateFlow<Forecast?>(null)
	val forecast: StateFlow<Forecast?> = _forecast.asStateFlow()
	private val lock = Mutex()

	/** Shows the cached forecast, then fetches a new one if it is stale. */
	fun refresh() {
		scope.launch(io) {
			lock.withLock {
				if (_forecast.value == null && cache.exists()) {
					runCatching { _forecast.value = parseForecast(cache.readText()) }
				}
				if (cache.exists() && clock() - cache.lastModified() < maxAgeMs) return@withLock
				runCatching {
					val json = fetch()
					_forecast.value = parseForecast(json) // only cache what parses
					cache.writeText(json)
					cache.setLastModified(clock())
				}
			}
		}
	}
}

private fun download(): String {
	val c = URL(FORECAST_URL).openConnection() as HttpURLConnection
	c.connectTimeout = 10_000
	c.readTimeout = 10_000
	return try {
		check(c.responseCode == 200) { "http ${c.responseCode}" }
		c.inputStream.use { it.reader().readText() }
	} finally {
		c.disconnect()
	}
}

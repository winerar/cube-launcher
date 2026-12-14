package io.github.winerar.cube.data.today

import org.json.JSONObject
import java.net.URLEncoder
import kotlin.math.roundToInt

/** A place the weather is for. Coordinates are kept rounded (see [rounded]). */
data class Place(val name: String, val lat: Double, val lon: Double) {
	/** Same spot for the weather, whatever it is called. */
	fun sameSpot(other: Place?) = other != null && rounded().let { it.lat == other.rounded().lat && it.lon == other.rounded().lon }

	/** Two decimals, about a kilometre: plenty for weather, and no more than that leaves the phone. */
	fun rounded() = copy(lat = round2(lat), lon = round2(lon))

	/** One line for storage: name, latitude, longitude. */
	fun encode() = "$name|$lat|$lon"

	companion object {
		fun decode(s: String?): Place? {
			val parts = s?.split('|') ?: return null
			if (parts.size != 3) return null
			return Place(parts[0], parts[1].toDoubleOrNull() ?: return null, parts[2].toDoubleOrNull() ?: return null)
		}
	}
}

private fun round2(v: Double) = (v * 100).roundToInt() / 100.0

/** Where the weather is for when nothing else is known. */
val BUENOS_AIRES = Place("buenos aires", -34.61, -58.38)

/**
 * The place to show: the phone's own, when the user chose it and it is known; else the
 * city picked in settings; else Buenos Aires.
 */
fun choosePlace(useDevice: Boolean, device: Place?, city: Place?): Place =
	(if (useDevice) device else null) ?: city ?: BUENOS_AIRES

/** The forecast request: now, and three days, in the place's own time zone. No key, no account. */
fun forecastUrl(p: Place): String {
	val r = p.rounded()
	return "https://api.open-meteo.com/v1/forecast?latitude=${r.lat}&longitude=${r.lon}" +
		"&current=temperature_2m,weather_code,wind_speed_10m" +
		"&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
		"&timezone=auto&forecast_days=3"
}

/** Open-Meteo's city search, in the interface language. */
fun searchUrl(query: String, language: String): String =
	"https://geocoding-api.open-meteo.com/v1/search?count=5&format=json" +
		"&language=$language&name=" + URLEncoder.encode(query.trim(), "UTF-8")

/** Cities from the search answer, named "city, region, country" as far as known. */
fun parseCities(json: String): List<Place> {
	val results = JSONObject(json).optJSONArray("results") ?: return emptyList()
	return (0 until results.length()).map { i ->
		val r = results.getJSONObject(i)
		val name = listOf("name", "admin1", "country")
			.mapNotNull { k -> r.optString(k).takeIf { it.isNotBlank() } }
			.distinct()
			.joinToString(", ")
		Place(name, r.getDouble("latitude"), r.getDouble("longitude")).rounded()
	}
}

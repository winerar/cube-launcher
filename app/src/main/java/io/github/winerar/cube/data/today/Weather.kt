package io.github.winerar.cube.data.today

import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.roundToInt

/** Weather in words the face can show; mapped from WMO codes. */
enum class Sky { Clear, Cloudy, Overcast, Fog, Drizzle, Rain, Snow, Showers, Storm }

/** WMO weather interpretation codes, as Open-Meteo returns them, folded into a few skies. */
fun skyOf(code: Int): Sky = when (code) {
	0, 1 -> Sky.Clear
	2 -> Sky.Cloudy
	3 -> Sky.Overcast
	45, 48 -> Sky.Fog
	in 51..57 -> Sky.Drizzle
	in 61..67 -> Sky.Rain
	in 71..77, 85, 86 -> Sky.Snow
	in 80..82 -> Sky.Showers
	in 95..99 -> Sky.Storm
	else -> Sky.Cloudy
}

data class Day(val date: LocalDate, val sky: Sky, val min: Int, val max: Int, val rain: Int)

data class Forecast(
	/** The time of the reading, local to the place. */
	val time: LocalDateTime,
	val temperature: Int,
	val sky: Sky,
	val wind: Int,
	val days: List<Day>,
)

/** Where the weather is for: Buenos Aires, fixed for now. */
object Place {
	const val LATITUDE = -34.61
	const val LONGITUDE = -58.38
	const val ZONE = "America/Argentina/Buenos_Aires"
}

/** The one request the face makes: now, and three days. No key, no account. */
val FORECAST_URL = "https://api.open-meteo.com/v1/forecast" +
	"?latitude=${Place.LATITUDE}&longitude=${Place.LONGITUDE}" +
	"&current=temperature_2m,weather_code,wind_speed_10m" +
	"&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
	"&timezone=${Place.ZONE.replace("/", "%2F")}&forecast_days=3"

/** Reads Open-Meteo's answer. Throws on anything it does not recognise. */
fun parseForecast(json: String): Forecast {
	val root = JSONObject(json)
	val now = root.getJSONObject("current")
	val daily = root.getJSONObject("daily")
	val dates = daily.getJSONArray("time")
	val days = (0 until dates.length()).map { i ->
		Day(
			date = LocalDate.parse(dates.getString(i)),
			sky = skyOf(daily.getJSONArray("weather_code").getInt(i)),
			min = daily.getJSONArray("temperature_2m_min").getDouble(i).roundToInt(),
			max = daily.getJSONArray("temperature_2m_max").getDouble(i).roundToInt(),
			rain = daily.getJSONArray("precipitation_probability_max").optInt(i, 0),
		)
	}
	return Forecast(
		time = LocalDateTime.parse(now.getString("time")),
		temperature = now.getDouble("temperature_2m").roundToInt(),
		sky = skyOf(now.getInt("weather_code")),
		wind = now.getDouble("wind_speed_10m").roundToInt(),
		days = days,
	)
}

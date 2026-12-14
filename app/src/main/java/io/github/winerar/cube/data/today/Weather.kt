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
	val place: Place,
	/** The time of the reading, local to the place. */
	val time: LocalDateTime,
	val temperature: Int,
	val sky: Sky,
	val wind: Int,
	val days: List<Day>,
)

/** Reads Open-Meteo's answer. Throws on anything it does not recognise. */
fun parseForecast(json: String, place: Place): Forecast {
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
		place = place,
		time = LocalDateTime.parse(now.getString("time")),
		temperature = now.getDouble("temperature_2m").roundToInt(),
		sky = skyOf(now.getInt("weather_code")),
		wind = now.getDouble("wind_speed_10m").roundToInt(),
		days = days,
	)
}

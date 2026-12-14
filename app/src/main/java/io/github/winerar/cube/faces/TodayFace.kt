package io.github.winerar.cube.faces

import android.Manifest
import android.content.pm.PackageManager
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import io.github.winerar.cube.R
import io.github.winerar.cube.cube.FaceId
import io.github.winerar.cube.cube.ReportScroll
import io.github.winerar.cube.cube.faceName
import io.github.winerar.cube.data.today.Event
import io.github.winerar.cube.data.today.Forecast
import io.github.winerar.cube.data.today.Place
import io.github.winerar.cube.data.today.Sky
import io.github.winerar.cube.data.today.choosePlace
import io.github.winerar.cube.system.LocationSource
import io.github.winerar.cube.data.today.byDay
import io.github.winerar.cube.data.today.readAgenda
import io.github.winerar.cube.ui.FrameButton
import io.github.winerar.cube.ui.Space
import io.github.winerar.cube.ui.Txt
import io.github.winerar.cube.ui.Type
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** How far ahead the calendar looks. */
private const val AGENDA_DAYS = 7L

/** Below this chance of rain (%) the forecast does not mention it. */
private const val RAIN_WORTH_SAYING = 30

/** What the today face needs to know about where the weather is for, and how to change it. */
class WeatherPlace(
	val useDevice: Boolean,
	val city: Place?,
	val locationAllowed: Boolean,
	val location: LocationSource,
	val onAskLocation: () -> Unit,
)

/**
 * Today: the weather where you are (or the city picked) and the week's calendar. Shows the
 * cached forecast at once; finds the place and asks for a new forecast when it opens.
 */
@Composable
fun TodayFace(
	active: Boolean,
	forecast: Forecast?,
	where: WeatherPlace,
	onShowCached: () -> Unit,
	onRefresh: (Place) -> Unit,
) {
	val context = LocalContext.current
	val locale = LocalConfiguration.current.locales[0]
	val here = stringResource(R.string.place_here)
	val zone = remember { ZoneId.systemDefault() }
	var allowed by remember {
		mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED)
	}
	var agenda by remember { mutableStateOf<List<Pair<LocalDate, List<Event>>>?>(null) }
	val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it }
	LaunchedEffect(active, where.useDevice, where.city, where.locationAllowed) {
		if (!active) return@LaunchedEffect
		onShowCached()
		val device = if (where.useDevice && where.locationAllowed) where.location.current(locale, here) else null
		onRefresh(choosePlace(where.useDevice, device, where.city))
	}
	LaunchedEffect(active, allowed) {
		if (active && allowed) {
			agenda = runCatching { byDay(readAgenda(context, LocalDate.now(zone), AGENDA_DAYS, zone), zone) }.getOrNull()
		}
	}
	TodayContent(
		forecast = forecast,
		today = LocalDate.now(zone),
		agenda = if (allowed) agenda.orEmpty() else null,
		times = timeFormat(context),
		zone = zone,
		onAllow = { ask.launch(Manifest.permission.READ_CALENDAR) },
		onAskLocation = if (where.useDevice && !where.locationAllowed) where.onAskLocation else null,
	)
}

@Composable
private fun timeFormat(context: android.content.Context): DateTimeFormatter {
	val locale = LocalConfiguration.current.locales[0]
	val is24 = remember(context) { DateFormat.is24HourFormat(context) }
	return remember(locale, is24) { DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm", locale) }
}

/** Today as drawn, from plain state. `agenda` is null while the calendar is not allowed. */
@Composable
fun TodayContent(
	forecast: Forecast?,
	today: LocalDate,
	agenda: List<Pair<LocalDate, List<Event>>>?,
	times: DateTimeFormatter,
	zone: ZoneId,
	onAllow: () -> Unit,
	/** Set while the weather could follow the phone but location is not allowed yet. */
	onAskLocation: (() -> Unit)? = null,
) {
	val locale = LocalConfiguration.current.locales[0]
	val days = remember(locale) { DateTimeFormatter.ofPattern("EEEE d", locale) }
	val shortDays = remember(locale) { DateTimeFormatter.ofPattern("EEE d", locale) }
	val list = rememberLazyListState()
	ReportScroll(list)
	val dayName = @Composable { d: LocalDate, short: Boolean ->
		when (d) {
			today -> stringResource(R.string.today_today)
			today.plusDays(1) -> stringResource(R.string.today_tomorrow)
			else -> (if (short) shortDays else days).format(d)
		}
	}
	LazyColumn(
		Modifier.fillMaxSize(),
		state = list,
		contentPadding = PaddingValues(Space.s2, Space.s4, Space.s2, Space.s5),
	) {
		item { FaceTitle(faceName(FaceId.Today)) }
		item(contentType = LABEL) {
			Label(stringResource(R.string.today_weather, forecast?.place?.name ?: "…"))
		}
		item {
			if (forecast == null) {
				Txt(stringResource(R.string.today_no_weather))
			} else {
				Column(verticalArrangement = Arrangement.spacedBy(Space.s1)) {
					Txt(
						stringResource(R.string.today_now, forecast.temperature, skyName(forecast.sky)),
						size = Type.step3, tight = true,
					)
					Txt(
						stringResource(R.string.today_wind, forecast.wind) + " · " +
							stringResource(R.string.today_updated, times.format(forecast.time)),
						size = Type.stepM1, tracked = true,
					)
					onAskLocation?.let {
						FrameButton(stringResource(R.string.today_use_location), it, Modifier.padding(vertical = Space.s2))
					}
					forecast.days.forEach { d ->
						Row(Modifier.fillMaxWidth().padding(top = Space.s2)) {
							Txt(dayName(d.date, true), Modifier.width(Space.s7 * 2), oneLine = true)
							Txt(stringResource(R.string.today_range, d.min, d.max), Modifier.width(Space.s7 + Space.s6), oneLine = true)
							// the chance of rain, once it is worth knowing
							val rain = if (d.rain >= RAIN_WORTH_SAYING) " " + stringResource(R.string.today_rain, d.rain) else ""
							Txt(skyName(d.sky) + rain, Modifier.weight(1f), oneLine = true)
						}
					}
				}
			}
		}
		item(contentType = LABEL) { Label(stringResource(R.string.today_calendar)) }
		when {
			agenda == null -> item {
				Column(verticalArrangement = Arrangement.spacedBy(Space.s3)) {
					Txt(stringResource(R.string.today_calendar_why))
					FrameButton(stringResource(R.string.today_calendar_allow), onAllow)
				}
			}
			agenda.isEmpty() -> item { Txt(stringResource(R.string.today_calendar_empty)) }
			else -> agenda.forEach { (day, events) ->
				item(contentType = LABEL) { Txt(dayName(day, false), Modifier.padding(top = Space.s3, bottom = Space.s1), bold = true) }
				items(events, contentType = { ROW }) { e ->
					Row(Modifier.fillMaxWidth().padding(vertical = Space.s1)) {
						val time = if (e.allDay) stringResource(R.string.today_all_day) else times.format(Instant.ofEpochMilli(e.begin).atZone(zone))
						Txt(time, Modifier.width(Space.s7 * 2), oneLine = true)
						Txt(e.title.ifBlank { "—" }, Modifier.weight(1f))
					}
				}
			}
		}
	}
}

@Composable
private fun Label(text: String) {
	Txt(text, Modifier.padding(top = Space.s5, bottom = Space.s2), size = Type.stepM1, tracked = true)
}

@Composable
private fun skyName(sky: Sky): String = stringResource(
	when (sky) {
		Sky.Clear -> R.string.sky_clear
		Sky.Cloudy -> R.string.sky_cloudy
		Sky.Overcast -> R.string.sky_overcast
		Sky.Fog -> R.string.sky_fog
		Sky.Drizzle -> R.string.sky_drizzle
		Sky.Rain -> R.string.sky_rain
		Sky.Snow -> R.string.sky_snow
		Sky.Showers -> R.string.sky_showers
		Sky.Storm -> R.string.sky_storm
	},
)


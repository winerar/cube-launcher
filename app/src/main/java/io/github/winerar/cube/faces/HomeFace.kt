package io.github.winerar.cube.faces

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import io.github.winerar.cube.R
import io.github.winerar.cube.cube.ReportScroll
import io.github.winerar.cube.data.IconSource
import io.github.winerar.cube.icons.AppEntry
import io.github.winerar.cube.ui.Space
import io.github.winerar.cube.ui.Txt
import io.github.winerar.cube.ui.Type
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** The battery as the home face shows it. */
data class Battery(val percent: Int, val charging: Boolean)

/** Home: the time, the date, the battery, and the pinned apps. Reads the clock and battery. */
@Composable
fun HomeFace(pinned: List<AppEntry>, source: IconSource, onOpen: (AppEntry) -> Unit, onUnpin: (AppEntry) -> Unit) {
	val context = LocalContext.current
	val locale = LocalConfiguration.current.locales[0]
	var now by remember { mutableStateOf(LocalDateTime.now()) }
	LaunchedEffect(Unit) {
		while (true) {
			now = LocalDateTime.now()
			// wake at the next minute
			delay(60_000L - (System.currentTimeMillis() % 60_000L))
		}
	}
	var battery by remember { mutableStateOf<Battery?>(null) }
	DisposableEffect(context) {
		val receiver = object : BroadcastReceiver() {
			override fun onReceive(c: Context, i: Intent) { battery = batteryOf(i) }
		}
		val sticky = ContextCompat.registerReceiver(
			context, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED,
		)
		sticky?.let { battery = batteryOf(it) }
		onDispose { context.unregisterReceiver(receiver) }
	}
	val time = DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm", locale).format(now)
	val date = DateTimeFormatter.ofPattern("EEEE, d MMMM", locale).format(now)
	HomeContent(time, date, battery, pinned, source, onOpen, onUnpin)
}

private fun batteryOf(i: Intent): Battery? {
	val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
	val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
	if (level < 0 || scale <= 0) return null
	val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
	val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
	return Battery(level * 100 / scale, charging)
}

/** Home as drawn, from plain state. */
@Composable
fun HomeContent(
	time: String,
	date: String,
	battery: Battery?,
	pinned: List<AppEntry>,
	source: IconSource,
	onOpen: (AppEntry) -> Unit,
	onUnpin: (AppEntry) -> Unit,
) {
	val list = rememberLazyListState()
	ReportScroll(list)
	LazyColumn(
		Modifier.fillMaxSize(),
		state = list,
		contentPadding = PaddingValues(Space.s2, Space.s4, Space.s2, Space.s5),
	) {
		item {
			Column(verticalArrangement = Arrangement.spacedBy(Space.s1)) {
				Txt(time, size = Type.step4, bold = true, tight = true, oneLine = true)
				Txt(date, size = Type.step0, tracked = true)
				battery?.let {
					val s = if (it.charging) R.string.battery_charging else R.string.battery
					Txt(stringResource(s, it.percent), size = Type.step0, tracked = true)
				}
			}
		}
		item { Txt(stringResource(R.string.home_pinned), Modifier.padding(top = Space.s6, bottom = Space.s2), size = Type.stepM1, tracked = true) }
		if (pinned.isEmpty()) {
			item { Txt(stringResource(R.string.home_pinned_empty)) }
		}
		items(pinned, key = { it.component.flattenToString() + it.user.hashCode() }) { app ->
			AppRow(app, source, onOpen = { onOpen(app) }, onLongPress = { onUnpin(app) })
		}
	}
}

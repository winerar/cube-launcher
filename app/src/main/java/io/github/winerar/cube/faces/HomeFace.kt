package io.github.winerar.cube.faces

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.winerar.cube.R
import io.github.winerar.cube.cube.ReportScroll
import io.github.winerar.cube.data.IconSource
import io.github.winerar.cube.icons.AppEntry
import io.github.winerar.cube.system.Battery
import io.github.winerar.cube.system.rememberBattery
import io.github.winerar.cube.system.rememberMinute
import io.github.winerar.cube.ui.Space
import io.github.winerar.cube.ui.Txt
import io.github.winerar.cube.ui.Type
import java.time.format.DateTimeFormatter

/** Home: the time, the date, the battery, and the pinned apps. */
@Composable
fun HomeFace(pinned: List<AppEntry>, source: IconSource, onOpen: (AppEntry) -> Unit, onUnpin: (AppEntry) -> Unit) {
	val context = LocalContext.current
	val locale = LocalConfiguration.current.locales[0]
	val now by rememberMinute()
	val battery by rememberBattery()
	val is24 = remember(context) { DateFormat.is24HourFormat(context) }
	val timeFormat = remember(locale, is24) { DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm", locale) }
	val dateFormat = remember(locale) { DateTimeFormatter.ofPattern("EEEE, d MMMM", locale) }
	HomeContent(timeFormat.format(now), dateFormat.format(now), battery, pinned, source, onOpen, onUnpin)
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
		item(contentType = LABEL) { Txt(stringResource(R.string.home_pinned), Modifier.padding(top = Space.s6, bottom = Space.s2), size = Type.stepM1, tracked = true) }
		if (pinned.isEmpty()) {
			item { Txt(stringResource(R.string.home_pinned_empty)) }
		}
		items(pinned, key = { it.key }, contentType = { ROW }) { app ->
			AppRow(app, source, onOpen = { onOpen(app) }, onLongPress = { onUnpin(app) })
		}
	}
}

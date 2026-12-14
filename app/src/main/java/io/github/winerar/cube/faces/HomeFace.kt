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
import io.github.winerar.cube.data.media.NowPlaying
import io.github.winerar.cube.ui.Choice
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import io.github.winerar.cube.system.Battery
import io.github.winerar.cube.system.rememberBattery
import io.github.winerar.cube.system.rememberMinute
import io.github.winerar.cube.ui.Space
import io.github.winerar.cube.ui.Txt
import io.github.winerar.cube.ui.Type
import java.time.format.DateTimeFormatter

/** Home: the time, the date, the battery, and the pinned apps. */
@Composable
fun HomeFace(
	pinned: List<AppEntry>,
	source: IconSource,
	media: NowPlaying?,
	controls: MediaControls,
	onOpen: (AppEntry) -> Unit,
	onUnpin: (AppEntry) -> Unit,
) {
	val context = LocalContext.current
	val locale = LocalConfiguration.current.locales[0]
	val now by rememberMinute()
	val battery by rememberBattery()
	val is24 = remember(context) { DateFormat.is24HourFormat(context) }
	val timeFormat = remember(locale, is24) { DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm", locale) }
	val dateFormat = remember(locale) { DateTimeFormatter.ofPattern("EEEE, d MMMM", locale) }
	HomeContent(timeFormat.format(now), dateFormat.format(now), battery, pinned, source, onOpen, onUnpin, media, controls)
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
	media: NowPlaying? = null,
	controls: MediaControls = MediaControls(),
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
		if (media != null) item(key = "media") { Media(media, controls) }
		item(contentType = LABEL) { Txt(stringResource(R.string.home_pinned), Modifier.padding(top = Space.s6, bottom = Space.s2), size = Type.stepM1, tracked = true) }
		if (pinned.isEmpty()) {
			item { Txt(stringResource(R.string.home_pinned_empty)) }
		}
		items(pinned, key = { it.key }, contentType = { ROW }) { app ->
			AppRow(app, source, onOpen = { onOpen(app) }, onLongPress = { onUnpin(app) })
		}
	}
}

/** The player's buttons, wired by the launcher. */
class MediaControls(
	val playPause: () -> Unit = {},
	val previous: () -> Unit = {},
	val next: () -> Unit = {},
	val open: () -> Unit = {},
)

/** What plays: title and artist (tap opens the player), then previous, play or pause, next. */
@Composable
private fun Media(m: NowPlaying, c: MediaControls) {
	Column(Modifier.padding(top = Space.s6), verticalArrangement = Arrangement.spacedBy(Space.s1)) {
		Txt(stringResource(R.string.media_label, m.app), Modifier.padding(bottom = Space.s1), size = Type.stepM1, tracked = true, oneLine = true)
		Column(Modifier.fillMaxWidth().clickable(onClick = c.open)) {
			Txt(m.title, size = Type.step1, oneLine = true)
			m.artist?.let { Txt(it, oneLine = true) }
		}
		Row(Modifier.padding(top = Space.s2), horizontalArrangement = Arrangement.spacedBy(Space.s2)) {
			if (m.canPrevious) Choice(stringResource(R.string.media_previous), picked = false, onClick = c.previous)
			Choice(stringResource(if (m.playing) R.string.media_pause else R.string.media_play), picked = true, onClick = c.playPause)
			if (m.canNext) Choice(stringResource(R.string.media_next), picked = false, onClick = c.next)
		}
	}
}

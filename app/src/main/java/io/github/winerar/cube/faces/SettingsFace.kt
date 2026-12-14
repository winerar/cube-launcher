package io.github.winerar.cube.faces

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.winerar.cube.R
import io.github.winerar.cube.cube.FaceId
import io.github.winerar.cube.cube.ReportScroll
import io.github.winerar.cube.cube.faceName
import io.github.winerar.cube.data.IconSource
import io.github.winerar.cube.data.today.BUENOS_AIRES
import io.github.winerar.cube.data.today.Place
import io.github.winerar.cube.ui.LocalPalette
import io.github.winerar.cube.ui.Lw
import io.github.winerar.cube.ui.Mono
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import io.github.winerar.cube.ui.Choice
import io.github.winerar.cube.ui.FrameButton
import io.github.winerar.cube.ui.Lines
import io.github.winerar.cube.ui.Space
import io.github.winerar.cube.ui.Txt
import io.github.winerar.cube.ui.Type

/** Everything settings shows and changes, as plain state, so tests can draw it. */
class SettingsModel(
	val lines: Lines,
	val inverted: Boolean,
	val icons: IconSource,
	val isHome: Boolean,
	val version: String,
	val onLines: (Lines) -> Unit = {},
	val onInverted: (Boolean) -> Unit = {},
	val onIcons: (IconSource) -> Unit = {},
	val onSetHome: () -> Unit = {},
	val onLanguage: () -> Unit = {},
	val onProbe: () -> Unit = {},
	/** The notes folder's name, null if none is picked. */
	val notesFolder: String? = null,
	val onNotesFolder: () -> Unit = {},
	/** Weather: from the phone's location, or the city's (null: the default city). */
	val weatherFromDevice: Boolean = true,
	val weatherCity: String? = null,
	val cityResults: List<Place> = emptyList(),
	val onWeatherFromDevice: () -> Unit = {},
	val onWeatherFromCity: () -> Unit = {},
	val onCitySearch: (String) -> Unit = {},
	val onCityPick: (Place) -> Unit = {},
	/** Music on home: notification access granted. */
	val mediaAccess: Boolean = false,
	val onMediaAccess: () -> Unit = {},
	val onAppInfo: () -> Unit = {},
	/** Contacts in search. */
	val contactsInSearch: Boolean = true,
	val contactsAllowed: Boolean = false,
	val onContactsInSearch: (Boolean) -> Unit = {},
	/** Lock screen wallpaper: null before trying, then whether it worked. */
	val lockSet: Boolean? = null,
	val onLockWallpaper: () -> Unit = {},
	val onTurningWallpaper: () -> Unit = {},
)

/** The launcher's own settings: theme, invert, icons, home role, language. */
@Composable
fun SettingsFace(m: SettingsModel) {
	val list = rememberLazyListState()
	ReportScroll(list)
	LazyColumn(
		Modifier.fillMaxSize(),
		state = list,
		contentPadding = PaddingValues(Space.s2, Space.s4, Space.s2, Space.s5),
		verticalArrangement = Arrangement.spacedBy(Space.s5),
	) {
		item { FaceTitle(faceName(FaceId.Settings)) }
		item {
			Section(stringResource(R.string.theme_title)) {
				Choice(stringResource(R.string.theme_prism), m.lines == Lines.Prism) { m.onLines(Lines.Prism) }
				Choice(stringResource(R.string.theme_mono), m.lines == Lines.Mono) { m.onLines(Lines.Mono) }
			}
		}
		item {
			Section(stringResource(R.string.invert)) {
				Choice(stringResource(R.string.invert_off), !m.inverted) { m.onInverted(false) }
				Choice(stringResource(R.string.invert_on), m.inverted) { m.onInverted(true) }
			}
		}
		item {
			Section(stringResource(R.string.icons_title), stringResource(R.string.settings_icons_note)) {
				Choice(stringResource(R.string.col_filled), m.icons == IconSource.Filled) { m.onIcons(IconSource.Filled) }
				Choice(stringResource(R.string.col_outline), m.icons == IconSource.Outline) { m.onIcons(IconSource.Outline) }
				Choice(stringResource(R.string.col_silhouette), m.icons == IconSource.Shape) { m.onIcons(IconSource.Shape) }
			}
		}
		item {
			Section(stringResource(R.string.home_title), stringResource(if (m.isHome) R.string.home_is_default else R.string.home_not_default)) {
				if (!m.isHome) FrameButton(stringResource(R.string.home_set), m.onSetHome)
			}
		}
		item { WeatherPlaceSection(m) }
		item {
			Section(stringResource(R.string.settings_music), stringResource(if (m.mediaAccess) R.string.settings_music_on else R.string.settings_music_why)) {
				if (!m.mediaAccess) {
					FrameButton(stringResource(R.string.settings_music_allow), m.onMediaAccess)
				}
			}
			if (!m.mediaAccess) {
				Column(Modifier.padding(top = Space.s2), verticalArrangement = Arrangement.spacedBy(Space.s2)) {
					Txt(stringResource(R.string.settings_music_restricted), size = Type.stepM1, tracked = true)
					FrameButton(stringResource(R.string.settings_app_info), m.onAppInfo)
				}
			}
		}
		item {
			Section(stringResource(R.string.settings_lock), stringResource(R.string.settings_lock_why)) {
				FrameButton(stringResource(R.string.settings_lock_turning), m.onTurningWallpaper)
				FrameButton(stringResource(R.string.settings_lock_set), m.onLockWallpaper)
			}
			Txt(stringResource(R.string.settings_lock_turning_note), Modifier.padding(top = Space.s2), size = Type.stepM1, tracked = true)
			m.lockSet?.let {
				Txt(
					stringResource(if (it) R.string.settings_lock_done else R.string.settings_lock_failed),
					Modifier.padding(top = Space.s2), size = Type.stepM1, tracked = true,
				)
			}
		}
		item {
			Section(stringResource(R.string.settings_contacts), stringResource(R.string.settings_contacts_why)) {
				Choice(stringResource(R.string.settings_contacts_on), m.contactsInSearch && m.contactsAllowed) { m.onContactsInSearch(true) }
				Choice(stringResource(R.string.settings_contacts_off), !(m.contactsInSearch && m.contactsAllowed)) { m.onContactsInSearch(false) }
			}
		}
		item {
			Section(stringResource(R.string.settings_notes), m.notesFolder ?: stringResource(R.string.settings_notes_none)) {
				FrameButton(stringResource(R.string.notes_pick), m.onNotesFolder)
			}
		}
		item {
			Section(stringResource(R.string.settings_language), stringResource(R.string.settings_language_note)) {
				FrameButton(stringResource(R.string.settings_language_button), m.onLanguage)
			}
		}
		item {
			Section(stringResource(R.string.settings_about), stringResource(R.string.settings_version, m.version)) {
				FrameButton(stringResource(R.string.settings_probe), m.onProbe)
			}
		}
	}
}

@Composable
private fun Section(title: String, note: String? = null, choices: @Composable () -> Unit) {
	Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s2)) {
		Txt(title, size = Type.stepM1, tracked = true)
		note?.let { Txt(it) }
		FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s2), verticalArrangement = Arrangement.spacedBy(Space.s2)) {
			choices()
		}
	}
}

/** Where the weather is for: the phone's place, or a city found by name. */
@Composable
private fun WeatherPlaceSection(m: SettingsModel) {
	var query by rememberSaveable { mutableStateOf("") }
	val palette = LocalPalette.current
	val city = m.weatherCity ?: BUENOS_AIRES.name
	Section(stringResource(R.string.settings_weather)) {
		Choice(stringResource(R.string.settings_weather_device), m.weatherFromDevice, m.onWeatherFromDevice)
		Choice(city, !m.weatherFromDevice, m.onWeatherFromCity)
	}
	BasicTextField(
		value = query,
		onValueChange = { query = it },
		singleLine = true,
		textStyle = TextStyle(color = palette.fg, fontFamily = Mono, fontSize = Type.step0),
		cursorBrush = palette.brush,
		keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
		keyboardActions = KeyboardActions(onSearch = { m.onCitySearch(query) }),
		modifier = Modifier
			.fillMaxWidth()
			.padding(top = Space.s2)
			.defaultMinSize(minHeight = Space.s7)
			.drawBehind { drawLine(palette.brush, Offset(0f, size.height), Offset(size.width, size.height), Lw.toPx()) }
			.padding(vertical = Space.s3),
		decorationBox = { field ->
			Box(contentAlignment = Alignment.CenterStart) {
				if (query.isEmpty()) Txt(stringResource(R.string.settings_weather_find))
				field()
			}
		},
	)
	Column(Modifier.padding(top = Space.s2)) {
		m.cityResults.forEach { p ->
			Box(
				Modifier.fillMaxWidth().defaultMinSize(minHeight = Space.s7).clickable { m.onCityPick(p); query = "" },
				contentAlignment = Alignment.CenterStart,
			) { Txt(p.name) }
		}
	}
}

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

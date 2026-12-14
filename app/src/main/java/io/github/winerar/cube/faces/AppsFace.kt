package io.github.winerar.cube.faces

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.winerar.cube.R
import io.github.winerar.cube.cube.FaceId
import io.github.winerar.cube.cube.ReportScroll
import io.github.winerar.cube.cube.faceName
import io.github.winerar.cube.data.IconSource
import io.github.winerar.cube.data.key
import io.github.winerar.cube.icons.AppEntry
import io.github.winerar.cube.ui.FrameButton
import io.github.winerar.cube.ui.Space
import io.github.winerar.cube.ui.Txt
import io.github.winerar.cube.ui.Type
import java.text.Normalizer
import java.util.Locale

/** The first letter an app is filed under: accents dropped, digits and symbols under "#". */
internal fun initialOf(label: String): String {
	val c = Normalizer.normalize(label.take(1), Normalizer.Form.NFD).firstOrNull()?.lowercaseChar() ?: '#'
	return if (c in 'a'..'z') c.toString() else "#"
}

/**
 * Apps, a to z, under their initials. A long press opens the app's actions below it:
 * pin to home, app info.
 */
@Composable
fun AppsFace(
	apps: List<AppEntry>?,
	pinned: List<String>,
	source: IconSource,
	onOpen: (AppEntry) -> Unit,
	onTogglePin: (AppEntry) -> Unit,
	onInfo: (AppEntry) -> Unit,
	initialOpen: String? = null,
) {
	var open by remember { mutableStateOf(initialOpen) }
	val list = rememberLazyListState()
	ReportScroll(list)
	val groups = remember(apps) { apps.orEmpty().groupBy { initialOf(it.label) }.toSortedMap(compareBy { if (it == "#") "{" else it }) }
	LazyColumn(
		Modifier.fillMaxSize(),
		state = list,
		contentPadding = PaddingValues(Space.s2, Space.s4, Space.s2, Space.s5),
	) {
		item { FaceTitle(faceName(FaceId.Apps)) }
		if (apps == null) item { Txt(stringResource(R.string.icons_loading)) }
		groups.forEach { (initial, inGroup) ->
			item(key = "#$initial") {
				Txt(initial, Modifier.padding(top = Space.s4, bottom = Space.s1), size = Type.stepM1, tracked = true)
			}
			items(inGroup, key = { it.key }) { app ->
				AppRow(app, source, onOpen = { onOpen(app) }, onLongPress = { open = if (open == app.key) null else app.key })
				if (open == app.key) {
					Row(Modifier.padding(start = Space.s7, bottom = Space.s2), horizontalArrangement = Arrangement.spacedBy(Space.s2)) {
						val pin = if (app.key in pinned) R.string.apps_unpin else R.string.apps_pin
						FrameButton(stringResource(pin), onClick = { onTogglePin(app); open = null })
						FrameButton(stringResource(R.string.apps_info), onClick = { onInfo(app); open = null })
					}
				}
			}
		}
	}
}

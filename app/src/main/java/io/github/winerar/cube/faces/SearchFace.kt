package io.github.winerar.cube.faces

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import io.github.winerar.cube.R
import io.github.winerar.cube.cube.FaceId
import io.github.winerar.cube.cube.ReportScroll
import io.github.winerar.cube.cube.faceName
import io.github.winerar.cube.data.IconSource
import io.github.winerar.cube.data.key
import io.github.winerar.cube.icons.AppEntry
import io.github.winerar.cube.ui.LocalPalette
import io.github.winerar.cube.ui.Lw
import io.github.winerar.cube.ui.Mono
import io.github.winerar.cube.ui.Space
import io.github.winerar.cube.ui.Txt
import io.github.winerar.cube.ui.Type
import java.text.Normalizer

/** Lowercase, accents dropped: "Cámara" matches "cam". */
internal fun fold(s: String): String =
	Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

/** Apps whose name has every word typed, those starting with the query first. */
internal fun match(apps: List<AppEntry>, query: String): List<AppEntry> {
	val q = fold(query.trim())
	if (q.isEmpty()) return emptyList()
	val words = q.split(' ').filter { it.isNotEmpty() }
	return apps
		.filter { app -> fold(app.label).let { name -> words.all { it in name } } }
		.sortedBy { if (fold(it.label).startsWith(q)) 0 else 1 }
}

/**
 * Search: the keyboard opens as soon as the face is in front. Enter opens the first app;
 * with nothing found it searches the web.
 */
@Composable
fun SearchFace(
	active: Boolean,
	apps: List<AppEntry>?,
	source: IconSource,
	onOpen: (AppEntry) -> Unit,
	onWeb: (String) -> Unit,
	initialQuery: String = "",
) {
	var query by rememberSaveable { mutableStateOf(initialQuery) }
	val focus = remember { FocusRequester() }
	LaunchedEffect(active) {
		if (active) focus.requestFocus() else query = ""
	}
	val found = remember(apps, query) { match(apps.orEmpty(), query) }
	val palette = LocalPalette.current
	val list = rememberLazyListState()
	ReportScroll(list)
	val go = { found.firstOrNull()?.let(onOpen) ?: query.takeIf { it.isNotBlank() }?.let(onWeb) }
	Column(Modifier.fillMaxSize().imePadding()) {
		Column(Modifier.padding(start = Space.s2, top = Space.s4, end = Space.s2)) {
			FaceTitle(faceName(FaceId.Search))
			BasicTextField(
				value = query,
				onValueChange = { query = it },
				singleLine = true,
				textStyle = TextStyle(color = palette.fg, fontFamily = Mono, fontSize = Type.step1),
				cursorBrush = palette.brush,
				keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Go),
				keyboardActions = KeyboardActions(onGo = { go() }),
				modifier = Modifier
					.fillMaxWidth()
					.focusRequester(focus)
					.defaultMinSize(minHeight = Space.s7)
					.drawBehind {
						drawLine(palette.brush, Offset(0f, size.height), Offset(size.width, size.height), Lw.toPx())
					}
					.padding(vertical = Space.s3),
				decorationBox = { field ->
					Box(contentAlignment = Alignment.CenterStart) {
						if (query.isEmpty()) Txt(stringResource(R.string.search_hint), size = Type.step1)
						field()
					}
				},
			)
		}
		LazyColumn(
			Modifier.fillMaxSize(),
			state = list,
			contentPadding = PaddingValues(Space.s2, Space.s4, Space.s2, Space.s5),
		) {
			items(found, key = { it.key }) { app -> AppRow(app, source, onOpen = { onOpen(app) }) }
			if (query.isNotBlank()) {
				item {
					Box(
						Modifier.fillMaxWidth().defaultMinSize(minHeight = Space.s7).clickable { onWeb(query) },
						contentAlignment = Alignment.CenterStart,
					) {
						Txt(stringResource(R.string.search_web, query.trim()), size = Type.step0)
					}
				}
			}
		}
	}
}

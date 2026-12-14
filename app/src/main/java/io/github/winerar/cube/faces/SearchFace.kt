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
import io.github.winerar.cube.data.match
import io.github.winerar.cube.data.ContactEntry
import io.github.winerar.cube.icons.lineIcon
import io.github.winerar.cube.ui.FrameButton
import io.github.winerar.cube.ui.LineIcon
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import kotlinx.coroutines.delay
import io.github.winerar.cube.icons.AppEntry
import io.github.winerar.cube.ui.LocalPalette
import io.github.winerar.cube.ui.Lw
import io.github.winerar.cube.ui.Mono
import io.github.winerar.cube.ui.Space
import io.github.winerar.cube.ui.Txt
import io.github.winerar.cube.ui.Type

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
	contacts: ContactsInSearch = ContactsInSearch(),
	initialQuery: String = "",
) {
	var query by rememberSaveable { mutableStateOf(initialQuery) }
	val focus = remember { FocusRequester() }
	// a clean field each visit: cleared when the face is left, not before it was ever shown
	var shown by remember { mutableStateOf(false) }
	LaunchedEffect(active) {
		if (active) {
			shown = true
			focus.requestFocus()
		} else if (shown) {
			query = ""
		}
	}
	val found = remember(apps, query) { match(apps.orEmpty(), query) }
	var people by remember { mutableStateOf(contacts.initial) }
	LaunchedEffect(query, contacts.allowed) {
		if (!contacts.allowed || query.isBlank()) {
			people = contacts.initial
			return@LaunchedEffect
		}
		delay(CONTACTS_PAUSE_MS) // typing on: wait for a pause before asking the provider
		people = contacts.search(query)
	}
	val palette = LocalPalette.current
	val list = rememberLazyListState()
	ReportScroll(list)
	val go = {
		found.firstOrNull()?.let(onOpen)
			?: people.firstOrNull()?.let(contacts.open)
			?: query.takeIf { it.isNotBlank() }?.let(onWeb)
	}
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
			items(found, key = { it.key }, contentType = { ROW }) { app -> AppRow(app, source, onOpen = { onOpen(app) }) }
			items(people, key = { "contact:" + it.lookupKey }, contentType = { ROW }) { person ->
				ContactRow(person) { contacts.open(person) }
			}
			if (query.isNotBlank() && contacts.onAllow != null) {
				item {
					FrameButton(stringResource(R.string.search_contacts_allow), contacts.onAllow, Modifier.padding(vertical = Space.s2))
				}
			}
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

/** Pause in typing before contacts are looked up, in ms. */
private const val CONTACTS_PAUSE_MS = 150L

/** Contacts in search, wired by the launcher. `onAllow` is set while they could be shown but are not allowed. */
class ContactsInSearch(
	val allowed: Boolean = false,
	val search: suspend (String) -> List<ContactEntry> = { emptyList() },
	val open: (ContactEntry) -> Unit = {},
	val onAllow: (() -> Unit)? = null,
	/** What to show before any search: for tests. */
	val initial: List<ContactEntry> = emptyList(),
)

/** A contact in the results: the person drawing and the name. */
@Composable
private fun ContactRow(c: ContactEntry, onOpen: () -> Unit) {
	Row(
		Modifier.fillMaxWidth().defaultMinSize(minHeight = Space.s7).clickable(onClick = onOpen).padding(vertical = Space.s1),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(Space.s3),
	) {
		lineIcon("contacts")?.let { LineIcon(it, LocalPalette.current.brush) }
		Txt(c.name, oneLine = true)
	}
}

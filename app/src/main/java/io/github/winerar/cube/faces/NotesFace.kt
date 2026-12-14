package io.github.winerar.cube.faces

import androidx.core.net.toUri
import android.provider.DocumentsContract
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import io.github.winerar.cube.R
import io.github.winerar.cube.cube.FaceId
import io.github.winerar.cube.cube.ReportScroll
import io.github.winerar.cube.cube.faceName
import io.github.winerar.cube.data.notes.NOTES_NAME
import io.github.winerar.cube.data.notes.NotesEditor
import io.github.winerar.cube.data.notes.NotesEditor.Status
import io.github.winerar.cube.ui.FrameButton
import io.github.winerar.cube.ui.LocalPalette
import io.github.winerar.cube.ui.Mono
import io.github.winerar.cube.ui.Space
import io.github.winerar.cube.ui.Txt
import io.github.winerar.cube.ui.Type

/** A folder's name as people know it: "Documents/notes" from "primary:Documents/notes". */
fun folderName(tree: String): String =
	runCatching { DocumentsContract.getTreeDocumentId(tree.toUri()).substringAfter(':') }
		.getOrDefault(tree)
		.ifEmpty { "/" }

/**
 * Notes: one Markdown file in a folder the user picks. The file is read when the face
 * comes to the front and written when typing stops and when the face is left.
 */
@Composable
fun NotesFace(active: Boolean, folder: String?, editor: NotesEditor?, onPick: () -> Unit) {
	LaunchedEffect(active, editor) {
		if (editor == null) return@LaunchedEffect
		if (active) editor.load() else editor.flush()
	}
	NotesContent(
		folder = folder?.let { remember(it) { folderName(it) } },
		text = editor?.text.orEmpty(),
		status = editor?.status ?: Status.Loading,
		onEdit = { editor?.edit(it) },
		onPick = onPick,
	)
}

/** Notes as drawn, from plain state. With no folder yet, it asks for one. */
@Composable
fun NotesContent(folder: String?, text: String, status: Status, onEdit: (String) -> Unit, onPick: () -> Unit) {
	val palette = LocalPalette.current
	val scroll = rememberScrollState()
	ReportScroll(scroll)
	Column(
		Modifier
			.fillMaxSize()
			.imePadding()
			.verticalScroll(scroll)
			.padding(start = Space.s2, top = Space.s4, end = Space.s2, bottom = Space.s5),
		verticalArrangement = Arrangement.spacedBy(Space.s3),
	) {
		FaceTitle(faceName(FaceId.Notes))
		if (folder == null) {
			Txt(stringResource(R.string.notes_intro, NOTES_NAME))
			FrameButton(stringResource(R.string.notes_pick), onPick)
			return@Column
		}
		val note = when (status) {
			Status.Loading -> stringResource(R.string.notes_loading)
			Status.Saved -> stringResource(R.string.notes_saved, "$folder/$NOTES_NAME")
			Status.Unsaved -> stringResource(R.string.notes_unsaved)
			Status.Failed -> stringResource(R.string.notes_failed)
		}
		Txt(note, size = Type.stepM1, tracked = true)
		if (status == Status.Failed) FrameButton(stringResource(R.string.notes_pick), onPick)
		BasicTextField(
			value = text,
			onValueChange = onEdit,
			enabled = status != Status.Loading && status != Status.Failed,
			textStyle = TextStyle(color = palette.fg, fontFamily = Mono, fontSize = Type.step0, lineHeight = Type.step0 * Type.lh),
			cursorBrush = palette.brush,
			keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
			modifier = Modifier.fillMaxWidth(),
			decorationBox = { field ->
				Box {
					if (text.isEmpty() && status == Status.Saved) Txt(stringResource(R.string.notes_hint))
					field()
				}
			},
		)
	}
}

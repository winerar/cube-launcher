package io.github.winerar.cube.data.notes

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Where the notes are kept: one Markdown file, read and written whole. */
interface NotesFile {
	suspend fun read(): String
	suspend fun write(text: String)
}

/** The file's name in the folder the user picked. */
const val NOTES_NAME = "notes.md"

/**
 * notes.md in a folder picked with the system folder picker (Storage Access Framework),
 * so it can sit in any synced folder. Plain DocumentsContract calls: the documentfile
 * library would add weight for three queries.
 */
class SafNotesFile(context: Context, private val tree: Uri) : NotesFile {
	private val resolver: ContentResolver = context.contentResolver
	private var doc: Uri? = null

	override suspend fun read(): String = withContext(Dispatchers.IO) {
		resolver.openInputStream(document())?.use { it.reader().readText() } ?: ""
	}

	override suspend fun write(text: String) = withContext(Dispatchers.IO) {
		val stream = resolver.openOutputStream(document(), "wt") ?: error("no stream for $NOTES_NAME")
		stream.use { it.write(text.toByteArray()) }
	}

	/** The file's URI: found in the folder, or made there the first time. */
	private fun document(): Uri = doc ?: (find() ?: create()).also { doc = it }

	private fun find(): Uri? {
		val parent = DocumentsContract.getTreeDocumentId(tree)
		val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parent)
		val columns = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME)
		resolver.query(children, columns, null, null, null)?.use { c ->
			while (c.moveToNext()) {
				if (c.getString(1) == NOTES_NAME) return DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0))
			}
		}
		return null
	}

	private fun create(): Uri {
		val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
		return DocumentsContract.createDocument(resolver, parent, "text/markdown", NOTES_NAME)
			?: error("could not create $NOTES_NAME")
	}
}

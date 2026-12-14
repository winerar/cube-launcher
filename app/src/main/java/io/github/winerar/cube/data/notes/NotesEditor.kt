package io.github.winerar.cube.data.notes

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The notes being edited. Typing changes the text at once; the file is written a moment
 * after typing stops, and at once when the face is left or the launcher goes away.
 * Coming back with nothing unsaved reads the file again, so edits made elsewhere (a synced
 * folder) show up.
 */
class NotesEditor(
	private val file: NotesFile,
	private val scope: CoroutineScope,
	private val debounceMs: Long = 800,
) {
	enum class Status { Loading, Saved, Unsaved, Failed }

	var text by mutableStateOf("")
		private set
	var status by mutableStateOf(Status.Loading)
		private set

	private var saved: String? = null
	private var pending: Job? = null
	private val io = Mutex()

	/** Reads the file, unless there are edits it would overwrite. */
	suspend fun load() {
		if (status == Status.Unsaved) return
		try {
			val fresh = io.withLock { file.read() }
			if (status == Status.Unsaved) return
			text = fresh
			saved = fresh
			status = Status.Saved
		} catch (e: CancellationException) {
			throw e
		} catch (_: Exception) {
			status = Status.Failed
		}
	}

	fun edit(new: String) {
		if (new == text) return
		text = new
		status = Status.Unsaved
		pending?.cancel()
		pending = scope.launch {
			delay(debounceMs)
			save()
		}
	}

	/** Writes now if anything is unsaved. */
	suspend fun flush() {
		pending?.cancel()
		if (text != saved) save()
	}

	/** Never cancelled half-way: the file is truncated before it is written. */
	private suspend fun save() = withContext(NonCancellable) {
		val t = text
		try {
			io.withLock { file.write(t) }
			saved = t
			if (text == t) status = Status.Saved
		} catch (_: Exception) {
			status = Status.Failed
		}
	}
}

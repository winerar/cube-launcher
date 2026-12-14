package io.github.winerar.cube.data.notes

import io.github.winerar.cube.data.notes.NotesEditor.Status
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** A notes file in memory that counts its writes and can be made to fail. */
private class FakeFile(var content: String = "") : NotesFile {
	val writes = mutableListOf<String>()
	var broken = false
	override suspend fun read(): String {
		check(!broken)
		return content
	}
	override suspend fun write(text: String) {
		check(!broken)
		content = text
		writes += text
	}
}

@OptIn(ExperimentalCoroutinesApi::class)
class NotesEditorTest {
	private fun TestScope.editor(file: NotesFile) = NotesEditor(file, backgroundScope, debounceMs = 800)

	@Test
	fun loadsTheFile() = runTest {
		val e = editor(FakeFile("# hola"))
		assertEquals(Status.Loading, e.status)
		e.load()
		assertEquals("# hola", e.text)
		assertEquals(Status.Saved, e.status)
	}

	@Test
	fun typingWritesOnceAfterAPause() = runTest {
		val file = FakeFile()
		val e = editor(file)
		e.load()
		e.edit("a")
		advanceTimeBy(500)
		e.edit("ab")
		advanceTimeBy(500)
		e.edit("abc")
		assertEquals(Status.Unsaved, e.status)
		assertEquals(emptyList<String>(), file.writes)
		advanceTimeBy(801)
		runCurrent()
		assertEquals(listOf("abc"), file.writes)
		assertEquals(Status.Saved, e.status)
	}

	@Test
	fun flushWritesAtOnceAndOnlyOnce() = runTest {
		val file = FakeFile()
		val e = editor(file)
		e.load()
		e.edit("now")
		e.flush()
		assertEquals(listOf("now"), file.writes)
		// the cancelled debounce does not write again
		advanceTimeBy(801)
		runCurrent()
		e.flush()
		assertEquals(listOf("now"), file.writes)
	}

	@Test
	fun reloadPicksUpChangesFromElsewhere() = runTest {
		val file = FakeFile("one")
		val e = editor(file)
		e.load()
		file.content = "synced from the computer"
		e.load()
		assertEquals("synced from the computer", e.text)
	}

	@Test
	fun reloadNeverDropsUnsavedTyping() = runTest {
		val file = FakeFile("one")
		val e = editor(file)
		e.load()
		e.edit("mine")
		file.content = "theirs"
		e.load()
		assertEquals("mine", e.text)
		// the pending write still goes out, and wins
		advanceTimeBy(801)
		runCurrent()
		assertEquals("mine", file.content)
	}

	@Test
	fun failureIsShownAndRecovers() = runTest {
		val file = FakeFile("x").apply { broken = true }
		val e = editor(file)
		e.load()
		assertEquals(Status.Failed, e.status)
		file.broken = false
		e.load()
		assertEquals(Status.Saved, e.status)
	}
}

package io.github.winerar.cube.faces

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FolderNameTest {
	@Test
	fun showsThePathInsideTheStorage() {
		val tree = "content://com.android.externalstorage.documents/tree/primary%3ADocuments%2Fnotes"
		assertEquals("Documents/notes", folderName(tree))
	}

	@Test
	fun theRootIsASlash() {
		assertEquals("/", folderName("content://com.android.externalstorage.documents/tree/primary%3A"))
	}
}

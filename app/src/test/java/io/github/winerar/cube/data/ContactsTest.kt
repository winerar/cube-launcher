package io.github.winerar.cube.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ContactsTest {
	private fun c(id: Long, name: String, key: String = "k$id") = ContactEntry(id, key, name)

	@Test
	fun namesStartingWithTheQueryComeFirst() {
		val found = listOf(c(1, "Juan Ángel"), c(2, "Ángela Ruiz"), c(3, "Andrés"))
		assertEquals(listOf("Andrés", "Ángela Ruiz", "Juan Ángel"), rankContacts(found, "an").map { it.name })
	}

	@Test
	fun oneRowPerPerson() {
		// the provider can return a person twice through two matching names
		val found = listOf(c(1, "Ana", key = "same"), c(1, "Ana", key = "same"), c(2, "Ana B"))
		assertEquals(2, rankContacts(found, "ana").size)
	}
}

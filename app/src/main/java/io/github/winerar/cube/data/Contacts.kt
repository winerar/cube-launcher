package io.github.winerar.cube.data

import androidx.compose.runtime.Immutable

/** A contact as search shows it; opened by its lookup key, which survives syncs. */
@Immutable
data class ContactEntry(val id: Long, val lookupKey: String, val name: String)

/** Contacts the provider matched, best first: names starting with the query, then the rest, a to z. */
fun rankContacts(found: List<ContactEntry>, query: String): List<ContactEntry> {
	val q = fold(query.trim())
	return found
		.distinctBy { it.lookupKey }
		.sortedWith(compareBy({ !fold(it.name).startsWith(q) }, { fold(it.name) }))
}

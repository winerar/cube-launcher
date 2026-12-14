package io.github.winerar.cube.system

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.Contacts
import io.github.winerar.cube.data.ContactEntry
import io.github.winerar.cube.data.rankContacts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** How many contacts search shows. */
private const val LIMIT = 6

/**
 * Contacts for search, read only while typing and only once allowed. The provider's own
 * filter does the matching (it knows names, nicknames and accents); we only order it.
 */
class ContactsSource(private val context: Context) {
	fun allowed(): Boolean =
		context.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

	suspend fun search(query: String): List<ContactEntry> = withContext(Dispatchers.IO) {
		if (!allowed() || query.isBlank()) return@withContext emptyList()
		val uri = Contacts.CONTENT_FILTER_URI.buildUpon()
			.appendPath(query.trim())
			.appendQueryParameter(ContactsContract.LIMIT_PARAM_KEY, (LIMIT * 2).toString())
			.build()
		val columns = arrayOf(Contacts._ID, Contacts.LOOKUP_KEY, Contacts.DISPLAY_NAME_PRIMARY)
		val out = mutableListOf<ContactEntry>()
		runCatching {
			context.contentResolver.query(uri, columns, null, null, null)?.use { c ->
				while (c.moveToNext()) {
					val name = c.getString(2) ?: continue
					out += ContactEntry(c.getLong(0), c.getString(1) ?: continue, name)
				}
			}
		}
		rankContacts(out, query).take(LIMIT)
	}

	fun open(contact: ContactEntry) {
		val uri: Uri = Contacts.getLookupUri(contact.id, contact.lookupKey)
		runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
	}
}

package io.github.winerar.cube.data

import android.content.Context
import androidx.core.content.edit
import androidx.compose.runtime.mutableStateOf
import io.github.winerar.cube.data.today.Place
import io.github.winerar.cube.ui.Lines

/** Where an app's icon comes from after our own drawing. */
enum class IconSource { Filled, Outline, Shape }

/**
 * The launcher's settings, kept in SharedPreferences and exposed as Compose state, so a
 * change redraws every face at once. Small and synchronous: a dependency would add nothing.
 */
class Prefs(context: Context) {
	private val sp = context.getSharedPreferences("cube", Context.MODE_PRIVATE)

	private val linesState = mutableStateOf(enumOr(sp.getString(LINES, null), Lines.Prism))
	private val invertedState = mutableStateOf(sp.getBoolean(INVERTED, false))
	private val iconsState = mutableStateOf(enumOr(sp.getString(ICONS, null), IconSource.Filled))
	private val pinnedState = mutableStateOf(sp.getString(PINNED, null)?.split('\n')?.filter { it.isNotEmpty() }.orEmpty())

	var lines: Lines
		get() = linesState.value
		set(v) { linesState.value = v; sp.edit { putString(LINES, v.name) } }
	var inverted: Boolean
		get() = invertedState.value
		set(v) { invertedState.value = v; sp.edit { putBoolean(INVERTED, v) } }
	var icons: IconSource
		get() = iconsState.value
		set(v) { iconsState.value = v; sp.edit { putString(ICONS, v.name) } }
	private val notesFolderState = mutableStateOf(sp.getString(NOTES, null))

	/** The folder the notes file lives in, as a document tree URI the user granted. */
	var notesFolder: String?
		get() = notesFolderState.value
		set(v) { notesFolderState.value = v; sp.edit { putString(NOTES, v) } }

	private val cityState = mutableStateOf(Place.decode(sp.getString(CITY, null)))
	private val useDeviceState = mutableStateOf(sp.getBoolean(USE_DEVICE, true))

	/** The city picked for the weather; null for the default. */
	var weatherCity: Place?
		get() = cityState.value
		set(v) { cityState.value = v; sp.edit { putString(CITY, v?.encode()) } }

	/** Weather for where the phone is, when location is allowed. */
	var weatherFromDevice: Boolean
		get() = useDeviceState.value
		set(v) { useDeviceState.value = v; sp.edit { putBoolean(USE_DEVICE, v) } }

	private val contactsState = mutableStateOf(sp.getBoolean(CONTACTS, true))

	/** Contacts in search, once allowed; false after a refusal, so search stops asking. */
	var contactsInSearch: Boolean
		get() = contactsState.value
		set(v) { contactsState.value = v; sp.edit { putBoolean(CONTACTS, v) } }

	/** Pinned apps on the home face, as AppEntry.key strings, in order. */
	val pinned: List<String> get() = pinnedState.value

	fun togglePin(key: String) {
		pinnedState.value = if (key in pinned) pinned - key else pinned + key
		sp.edit { putString(PINNED, pinned.joinToString("\n")) }
	}

	private companion object {
		const val LINES = "lines"
		const val INVERTED = "inverted"
		const val ICONS = "icons"
		const val PINNED = "pinned"
		const val NOTES = "notes_folder"
		const val CONTACTS = "contacts_in_search"
		const val CITY = "weather_city"
		const val USE_DEVICE = "weather_device"

		inline fun <reified E : Enum<E>> enumOr(name: String?, fallback: E): E =
			enumValues<E>().firstOrNull { it.name == name } ?: fallback
	}
}

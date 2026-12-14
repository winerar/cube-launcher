package io.github.winerar.cube.data

import io.github.winerar.cube.icons.AppEntry
import java.text.Normalizer

// Matching and filing app names. Pure functions, unit-tested.

private val MARKS = Regex("\\p{Mn}+")

/** Lowercase, accents dropped: "Cámara" and "camara" are the same. */
fun fold(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFD).replace(MARKS, "").lowercase()

/** The letter an app is filed under: a–z with accents dropped, anything else under "#". */
fun initialOf(label: String): String {
	val c = fold(label.take(1)).firstOrNull() ?: return "#"
	return if (c in 'a'..'z') c.toString() else "#"
}

/** Apps grouped by initial, a to z, "#" last. */
fun byInitial(apps: List<AppEntry>): Map<String, List<AppEntry>> =
	apps.groupBy { initialOf(it.label) }.toSortedMap(compareBy { if (it == "#") "{" else it })

/** Apps whose name has every typed word in it; those starting with the query come first. */
fun match(apps: List<AppEntry>, query: String): List<AppEntry> {
	val q = fold(query.trim())
	if (q.isEmpty()) return emptyList()
	val words = q.split(' ').filter { it.isNotEmpty() }
	return apps
		.map { it to fold(it.label) }
		.filter { (_, name) -> words.all { it in name } }
		.sortedBy { (_, name) -> if (name.startsWith(q)) 0 else 1 }
		.map { it.first }
}

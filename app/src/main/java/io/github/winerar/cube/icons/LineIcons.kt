package io.github.winerar.cube.icons

// Our own icon pack: 1-unit lines on a 24-unit grid, square ends (see docs/icons.md).
// Logos of other companies are drawn for this personal build only; they are their
// owners' trademarks and are not covered by the repository's license.

private val PATHS = mapOf(
	"calculator" to "M5 3h14v18H5z M8 6h8v4H8z M8 14h1 M12 14h1 M16 14h1 M8 18h1 M12 18h1 M16 18h1",
	"calendar" to "M3 5h18v16H3z M3 10h18 M8 3v4 M16 3v4",
	"camera" to "M3 7h4l2-3h6l2 3h4v13H3z M12 10a4 4 0 1 0 0 8a4 4 0 1 0 0-8z",
	"clock" to "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18z M12 7v5l3 3",
	"contacts" to "M12 4a4 4 0 1 0 0 8a4 4 0 1 0 0-8z M4 21a8 8 0 0 1 16 0",
	"files" to "M3 6h7l2 2h9v12H3z",
	"gallery" to "M3 4h18v16H3z M3 16l5-5 5 5 3-3 5 5",
	"mail" to "M3 5h18v14H3z M3 5l9 8 9-8",
	"maps" to "M12 21s-7-6-7-12a7 7 0 0 1 14 0c0 6-7 12-7 12z M12 6.5a2.5 2.5 0 1 0 0 5a2.5 2.5 0 1 0 0-5z",
	"messages" to "M4 5h16v11H9l-5 4z",
	"music" to "M9 18V5l11-2v13 M6 15a3 3 0 1 0 0 6a3 3 0 1 0 0-6z M17 13a3 3 0 1 0 0 6a3 3 0 1 0 0-6z",
	"notes" to "M5 3h14v18H5z M8 8h8 M8 12h8 M8 16h5",
	"phone" to "M6 3h4l1 5-2.5 1.5a11 11 0 0 0 6 6L16 13l5 1v4a2 2 0 0 1-2 2A16 16 0 0 1 4 5a2 2 0 0 1 2-2z",
	"settings" to "M12 9a3 3 0 1 0 0 6a3 3 0 1 0 0-6z M12 2v3 M12 19v3 M2 12h3 M19 12h3 M5 5l2 2 M17 17l2 2 M5 19l2-2 M17 7l2-2",
	"weather" to "M7 18h10a4 4 0 0 0 0-8a6 6 0 0 0-11.5 1.5A3.5 3.5 0 0 0 7 18z",
	"firefox" to "M12 3a9 9 0 1 0 9 9 M21 12c0-3-2-6-5-7 1 2 0 4-2 4-3 0-4 3-2 5",
	"monisto" to "M5 7a7 3 0 1 0 14 0a7 3 0 1 0-14 0z M5 7v5a7 3 0 0 0 14 0V7 M5 12v5a7 3 0 0 0 14 0v-5",
	"spotify" to "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18z M7 9c4-1 7-1 10 1 M8 12.5c3-.8 6-.5 8 1 M9 16c2-.5 4-.3 6 .7",
	"telegram" to "M21 4L3 11l6 2 2 7 3-4 5 4z M9 13l12-9",
	"whatsapp" to "M4 20l1.5-4A8 8 0 1 1 8 18.5z M9 9c0 3 3 6 6 6l1-2-2-1-1 1c-1-.5-2-1.5-2.5-2.5l1-1-1-2z",
	"youtube" to "M3 6h18v12H3z M10 9v6l5-3z",
)

/** Which drawing each package gets. Xiaomi, Google and AOSP variants of the same app share one. */
private val PACKAGES = mapOf(
	"com.miui.calculator" to "calculator",
	"com.google.android.calculator" to "calculator",
	"com.xiaomi.calendar" to "calendar",
	"com.android.calendar" to "calendar",
	"com.google.android.calendar" to "calendar",
	"com.android.camera" to "camera",
	"com.google.android.GoogleCamera" to "camera",
	"com.android.deskclock" to "clock",
	"com.google.android.deskclock" to "clock",
	"com.android.contacts" to "contacts",
	"com.google.android.contacts" to "contacts",
	"com.android.fileexplorer" to "files",
	"com.mi.android.globalFileexplorer" to "files",
	"com.google.android.apps.nbu.files" to "files",
	"com.miui.gallery" to "gallery",
	"com.google.android.apps.photos" to "gallery",
	"com.google.android.gm" to "mail",
	"com.android.email" to "mail",
	"com.google.android.apps.maps" to "maps",
	"com.android.mms" to "messages",
	"com.google.android.apps.messaging" to "messages",
	"com.miui.player" to "music",
	"com.google.android.apps.youtube.music" to "music",
	"com.miui.notes" to "notes",
	"com.google.android.keep" to "notes",
	"com.android.dialer" to "phone",
	"com.google.android.dialer" to "phone",
	"com.android.settings" to "settings",
	"com.miui.weather2" to "weather",
	"org.mozilla.firefox" to "firefox",
	"com.spotify.music" to "spotify",
	"org.telegram.messenger" to "telegram",
	"org.telegram.messenger.web" to "telegram",
	"com.whatsapp" to "whatsapp",
	"com.google.android.youtube" to "youtube",
)

/** Our drawing for an app, by package, else by its name; null when we have none. */
fun lineIconFor(packageName: String, label: String): String? =
	PATHS[PACKAGES[packageName] ?: label.lowercase()]

/** One drawing of the pack by name, for the launcher's own rows (contacts in search). */
fun lineIcon(name: String): String? = PATHS[name]

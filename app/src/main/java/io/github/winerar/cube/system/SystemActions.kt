package io.github.winerar.cube.system

import android.app.SearchManager
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import io.github.winerar.cube.icons.AppEntry

/**
 * Everything the launcher asks of the system. Each call swallows the failures that are
 * not ours (an app disabled since the list was read, a settings screen HyperOS lacks):
 * a home screen must never crash on a tap.
 */
class SystemActions(private val context: Context) {
	private val launcher = context.getSystemService(LauncherApps::class.java)

	fun open(app: AppEntry) {
		runCatching { launcher.startMainActivity(app.component, app.user, null, null) }
	}

	fun appInfo(app: AppEntry) {
		runCatching { launcher.startAppDetailsActivity(app.component, app.user, Rect(), Bundle.EMPTY) }
	}

	fun webSearch(query: String) = start(Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, query))

	fun homeSettings() = start(Intent(Settings.ACTION_HOME_SETTINGS))

	fun languageSettings() = start(
		Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", context.packageName, null)),
	)

	fun isDefaultHome(): Boolean = context.getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_HOME)

	/** cube's own app info page: where Android lets a sideloaded app's restricted settings be allowed. */
	fun cubeInfo() = start(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))

	fun start(intent: Intent) {
		runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
	}
}

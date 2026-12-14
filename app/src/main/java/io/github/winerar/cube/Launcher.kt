package io.github.winerar.cube

import android.app.SearchManager
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import io.github.winerar.cube.cube.Cube
import io.github.winerar.cube.cube.CubeState
import io.github.winerar.cube.cube.FaceId
import io.github.winerar.cube.data.Prefs
import io.github.winerar.cube.data.key
import io.github.winerar.cube.data.rememberApps
import io.github.winerar.cube.faces.AppsFace
import io.github.winerar.cube.faces.HomeFace
import io.github.winerar.cube.faces.SearchFace
import io.github.winerar.cube.faces.SettingsFace
import io.github.winerar.cube.faces.SettingsModel
import io.github.winerar.cube.faces.SoonFace
import io.github.winerar.cube.icons.AppEntry
import io.github.winerar.cube.icons.launch
import io.github.winerar.cube.probe.ProbeScreen
import io.github.winerar.cube.ui.LocalPalette
import io.github.winerar.cube.ui.palette
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.os.Bundle
import android.app.Activity
import kotlinx.coroutines.launch

/** Home presses the activity has seen: `animate` when it was already in front. */
class HomePress(val count: Int, val animate: Boolean)

/** The launcher: the cube with its six faces, wired to the system and to settings. */
@Composable
fun Launcher(prefs: Prefs, home: HomePress, resumes: Int) {
	val context = LocalContext.current
	val apps by rememberApps()
	val cube = remember { CubeState() }
	val scope = rememberCoroutineScope()
	var probe by remember { mutableStateOf(false) }
	val pal = palette(prefs.lines, prefs.inverted)

	LaunchedEffect(home.count) {
		if (home.count == 0) return@LaunchedEffect
		probe = false
		if (home.animate) cube.goTo(FaceId.Home) else cube.jump(FaceId.Home)
	}
	BackHandler { if (probe) probe = false else scope.launch { cube.goTo(FaceId.Home) } }

	// status and navigation bar icons dark on the white page
	val view = LocalView.current
	SideEffect {
		(view.context as? Activity)?.window?.let { w ->
			WindowCompat.getInsetsController(w, view).apply {
				isAppearanceLightStatusBars = prefs.inverted
				isAppearanceLightNavigationBars = prefs.inverted
			}
		}
	}

	if (probe) return ProbeScreen(resumes)
	val open = { app: AppEntry -> launch(context, app) }
	CompositionLocalProvider(LocalPalette provides pal) {
		Cube(cube, onInvert = { prefs.inverted = !prefs.inverted }) { face, active ->
			when (face) {
				FaceId.Home -> {
					val byKey = apps.orEmpty().associateBy { it.key }
					HomeFace(prefs.pinned.mapNotNull { byKey[it] }, prefs.icons, open) { prefs.togglePin(it.key) }
				}
				FaceId.Apps -> AppsFace(
					apps, prefs.pinned, prefs.icons, open,
					onTogglePin = { prefs.togglePin(it.key) },
					onInfo = { appInfo(context, it) },
				)
				FaceId.Search -> SearchFace(active, apps, prefs.icons, open, onWeb = { webSearch(context, it) })
				FaceId.Settings -> SettingsFace(
					SettingsModel(
						lines = prefs.lines,
						inverted = prefs.inverted,
						icons = prefs.icons,
						isHome = remember(resumes) { isDefaultHome(context) },
						version = BuildConfig.VERSION_NAME,
						onLines = { prefs.lines = it },
						onInverted = { prefs.inverted = it },
						onIcons = { prefs.icons = it },
						onSetHome = { start(context, Intent(Settings.ACTION_HOME_SETTINGS)) },
						onLanguage = {
							start(context, Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", context.packageName, null)))
						},
						onProbe = { probe = true },
					),
				)
				FaceId.Notes -> SoonFace(face, stringResource(R.string.soon_notes))
				FaceId.Today -> SoonFace(face, stringResource(R.string.soon_today))
			}
		}
	}
}

private fun start(context: Context, intent: Intent) {
	runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

private fun appInfo(context: Context, app: AppEntry) {
	context.getSystemService(LauncherApps::class.java)
		.startAppDetailsActivity(app.component, app.user, Rect(), Bundle.EMPTY)
}

private fun webSearch(context: Context, query: String) {
	start(context, Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, query))
}

fun isDefaultHome(context: Context): Boolean =
	context.getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_HOME)

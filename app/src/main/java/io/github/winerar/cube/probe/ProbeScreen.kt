package io.github.winerar.cube.probe

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.winerar.cube.BuildConfig
import io.github.winerar.cube.R
import io.github.winerar.cube.icons.AppEntry
import io.github.winerar.cube.icons.launch
import io.github.winerar.cube.icons.loadApps
import io.github.winerar.cube.ui.IconSize
import io.github.winerar.cube.ui.Ink
import io.github.winerar.cube.ui.InkMask
import io.github.winerar.cube.ui.LetterIcon
import io.github.winerar.cube.ui.LineIcon
import io.github.winerar.cube.ui.Lines
import io.github.winerar.cube.ui.Lw
import io.github.winerar.cube.ui.Space
import io.github.winerar.cube.ui.Txt
import io.github.winerar.cube.ui.Type
import io.github.winerar.cube.ui.inkBrush

/**
 * The probe: one scrolling page to try on the phone before the real launcher.
 * It checks the home role and HyperOS gestures, compares line weights, and shows
 * four icon sources side by side for every installed app.
 */
@Composable
fun ProbeScreen(resumes: Int) {
	val context = LocalContext.current
	val density = LocalDensity.current
	val sizePx = with(density) { IconSize.roundToPx() }
	val linePx = with(density) { Lw.roundToPx() }.coerceAtLeast(1)
	var apps by remember { mutableStateOf<List<AppEntry>?>(null) }
	LaunchedEffect(Unit) { apps = loadApps(context, sizePx, linePx) }
	ProbeContent(
		apps = apps,
		isHome = remember(resumes) { isDefaultHome(context) },
		nav = remember(resumes) { navigationMode(context) },
		onSetHome = {
			context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
		},
		onOpen = { launch(context, it) },
	)
}

/** The probe as drawn, from plain state: what the screenshot tests render. */
@Composable
fun ProbeContent(
	apps: List<AppEntry>?,
	isHome: Boolean,
	nav: Int,
	onSetHome: () -> Unit,
	onOpen: (AppEntry) -> Unit,
	initialLines: Lines = Lines.Prism,
) {
	var lines by rememberSaveable { mutableStateOf(initialLines) }
	val brush = inkBrush(lines)
	val density = LocalDensity.current
	val bars = WindowInsets.safeDrawing.asPaddingValues()

	LazyColumn(
		modifier = Modifier.fillMaxSize().background(Ink.bg),
		contentPadding = PaddingValues(
			start = Space.s4,
			end = Space.s4,
			top = bars.calculateTopPadding() + Space.s5,
			bottom = bars.calculateBottomPadding() + Space.s7,
		),
		verticalArrangement = Arrangement.spacedBy(Space.s6),
	) {
		item {
			Column(verticalArrangement = Arrangement.spacedBy(Space.s3)) {
				Txt(stringResource(R.string.probe_title), size = Type.step3, tight = true)
				Txt(stringResource(R.string.probe_lead, BuildConfig.VERSION_NAME), size = Type.step0)
			}
		}
		item {
			Section(stringResource(R.string.home_title)) {
				Txt(stringResource(if (isHome) R.string.home_is_default else R.string.home_not_default))
				Txt(stringResource(R.string.home_nav, stringResource(nav)))
				if (!isHome) {
					FrameButton(stringResource(R.string.home_set), brush, onSetHome)
				}
				Spacer(Modifier.height(Space.s2))
				Txt(stringResource(R.string.home_try), size = Type.stepM1, tracked = true)
				listOf(R.string.step_1, R.string.step_2, R.string.step_3, R.string.step_4, R.string.step_5)
					.forEachIndexed { i, s -> Txt("${i + 1}. " + stringResource(s)) }
			}
		}
		item {
			Section(stringResource(R.string.theme_title)) {
				Row(horizontalArrangement = Arrangement.spacedBy(Space.s3)) {
					Choice(stringResource(R.string.theme_prism), lines == Lines.Prism, brush) { lines = Lines.Prism }
					Choice(stringResource(R.string.theme_mono), lines == Lines.Mono, brush) { lines = Lines.Mono }
				}
			}
		}
		item {
			Section(stringResource(R.string.lines_title)) {
				Row(horizontalArrangement = Arrangement.spacedBy(Space.s4)) {
					LineSample(stringResource(R.string.lines_px), with(density) { 1.toDp() }, brush)
					LineSample(stringResource(R.string.lines_dp), Lw, brush)
				}
				Txt(stringResource(R.string.lines_note), size = Type.stepM1, tracked = true)
			}
		}
		item {
			Section(stringResource(R.string.icons_title)) {
				val list = apps
				if (list == null) {
					Txt(stringResource(R.string.icons_loading))
				} else {
					val withMono = list.count { it.mono != null }
					Txt(stringResource(R.string.icons_counts, list.size, withMono, list.size - withMono))
					Txt(stringResource(R.string.icons_note), size = Type.stepM1, tracked = true)
				}
				Row(Modifier.fillMaxWidth().padding(top = Space.s3), verticalAlignment = Alignment.Bottom) {
					Spacer(Modifier.weight(1f))
					listOf(R.string.col_filled, R.string.col_outline, R.string.col_silhouette, R.string.col_ours).forEach {
						Box(Modifier.width(CELL).padding(start = Space.s1), contentAlignment = Alignment.Center) {
							Txt(stringResource(it), size = Type.stepM1, oneLine = true)
						}
					}
				}
			}
		}
		items(apps.orEmpty(), key = { it.component.flattenToString() + it.user.hashCode() }) { app ->
			AppRow(app, brush) { onOpen(app) }
		}
	}
}

/** A cell of the icon table: the icon plus room around it. */
private val CELL = IconSize + Space.s5

@Composable
private fun AppRow(app: AppEntry, brush: Brush, onOpen: () -> Unit) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.height(Space.s7 + Space.s2)
			.topLine(brush)
			.clickable(onClick = onOpen),
		verticalAlignment = Alignment.CenterVertically,
	) {
		Txt(app.label, Modifier.weight(1f), size = Type.step0, oneLine = true)
		Cell { app.mono?.let { InkMask(it, brush) } ?: Missing() }
		Cell { app.outline?.let { InkMask(it, brush) } ?: Missing() }
		Cell { app.silhouette?.let { InkMask(it, brush) } ?: Missing() }
		Cell { app.ours?.let { LineIcon(it, brush) } ?: LetterIcon(app.label.take(1), brush) }
	}
}

@Composable
private fun Cell(content: @Composable () -> Unit) {
	Box(Modifier.width(CELL), contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun Missing() = Txt("—", size = Type.stepM1)

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
	Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s2)) {
		Txt(title, size = Type.step1, bold = true)
		content()
	}
}

@Composable
private fun FrameButton(text: String, brush: Brush, onClick: () -> Unit) {
	Box(
		Modifier.border(Lw, brush, RectangleShape).clickable(onClick = onClick).padding(horizontal = Space.s4, vertical = Space.s3),
	) { Txt(text) }
}

/** A choice of two: the picked one is framed. */
@Composable
private fun Choice(text: String, picked: Boolean, brush: Brush, onClick: () -> Unit) {
	val frame = if (picked) Modifier.border(Lw, brush, RectangleShape) else Modifier
	Box(frame.clickable(onClick = onClick).padding(horizontal = Space.s3, vertical = Space.s2)) { Txt(text) }
}

@Composable
private fun LineSample(label: String, width: Dp, brush: Brush) {
	Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.s2)) {
		Box(Modifier.size(Space.s7 * 2, Space.s7).border(width, brush, RectangleShape))
		Txt(label, size = Type.stepM1)
	}
}

/** A line along the top edge, in the ink. */
private fun Modifier.topLine(brush: Brush) = drawBehind {
	drawLine(brush, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = Lw.toPx())
}

private fun isDefaultHome(context: Context): Boolean =
	context.getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_HOME)

/** The system's navigation mode: AOSP's setting, then HyperOS's full-screen gesture switch. */
private fun navigationMode(context: Context): Int {
	val cr = context.contentResolver
	return when (Settings.Secure.getInt(cr, "navigation_mode", -1)) {
		2 -> R.string.nav_gestures
		1 -> R.string.nav_two_buttons
		0 -> if (Settings.Global.getInt(cr, "force_fsg_nav_bar", 0) == 1) R.string.nav_gestures else R.string.nav_three_buttons
		else -> if (Settings.Global.getInt(cr, "force_fsg_nav_bar", 0) == 1) R.string.nav_gestures else R.string.nav_unknown
	}
}

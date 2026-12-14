package io.github.winerar.cube.faces

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import io.github.winerar.cube.data.IconSource
import io.github.winerar.cube.icons.AppEntry
import io.github.winerar.cube.ui.IconSize
import io.github.winerar.cube.ui.InkMask
import io.github.winerar.cube.ui.LetterIcon
import io.github.winerar.cube.ui.LineIcon
import io.github.winerar.cube.ui.LocalPalette
import io.github.winerar.cube.ui.Space
import io.github.winerar.cube.ui.Txt
import io.github.winerar.cube.ui.Type

/** Lazy list content types: rows of apps reuse each other's nodes, labels theirs. */
internal const val ROW = 0
internal const val LABEL = 1

/** An app's icon: our drawing if we have one, else its mono layer as picked in settings, else a letter. */
@Composable
fun AppIcon(app: AppEntry, source: IconSource, size: Dp = IconSize) {
	val brush = LocalPalette.current.brush
	val ours = app.ours
	if (ours != null) return LineIcon(ours, brush, size)
	val mask = when (source) {
		IconSource.Filled -> app.mono
		IconSource.Outline -> app.outline
		IconSource.Shape -> app.silhouette
	}
	if (mask != null) InkMask(mask, brush, size) else LetterIcon(app.label.take(1), brush, size)
}

/** One app in a list: icon and name, a 48 dp row. Tap opens it; a long press is for actions. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppRow(
	app: AppEntry,
	source: IconSource,
	onOpen: () -> Unit,
	modifier: Modifier = Modifier,
	onLongPress: (() -> Unit)? = null,
) {
	Row(
		modifier
			.fillMaxWidth()
			.defaultMinSize(minHeight = Space.s7)
			.combinedClickable(onClick = onOpen, onLongClick = onLongPress)
			.padding(vertical = Space.s1),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(Space.s3),
	) {
		AppIcon(app, source)
		Txt(app.label, size = Type.step0, oneLine = true)
	}
}

/** A face's heading, the site's "/page" style. */
@Composable
fun FaceTitle(name: String, modifier: Modifier = Modifier) {
	Txt("/$name", modifier.padding(bottom = Space.s4), size = Type.step3, tight = true, oneLine = true)
}

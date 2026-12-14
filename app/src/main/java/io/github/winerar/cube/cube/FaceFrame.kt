package io.github.winerar.cube.cube

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Constraints
import io.github.winerar.cube.R
import io.github.winerar.cube.ui.LocalPalette
import io.github.winerar.cube.ui.Lw
import io.github.winerar.cube.ui.Space
import io.github.winerar.cube.ui.Swipe
import io.github.winerar.cube.ui.Turn
import io.github.winerar.cube.ui.Txt
import io.github.winerar.cube.ui.Type
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/** The band along each side of a face that names and turns to the next face (the site's --edge on phones). */
internal val Edge = Space.s6

/** One face: its frame, four edge labels that turn the cube, two corner captions, and the body. */
@Composable
internal fun FaceFrame(
	held: Pos,
	live: Boolean,
	modifier: Modifier,
	onTurn: (Dir) -> Unit,
	onHome: () -> Unit,
	onInvert: () -> Unit,
	body: @Composable () -> Unit,
) {
	val palette = LocalPalette.current
	Box(
		modifier
			.fillMaxSize()
			.background(palette.bg)
			.then(if (live) Modifier else Modifier.clearAndSetSemantics {}),
	) {
		Box(
			Modifier
				.fillMaxSize()
				.windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
				.border(Lw, palette.brush, RectangleShape),
		) {
			Box(Modifier.fillMaxSize().padding(Edge).clipToBounds()) { body() }
			for (d in Dir.entries) EdgeLabel(d, neighbour(held, d), onTurn)
			// corners, level with the top and bottom bands, as on the site's phones
			Corner(Alignment.TopStart, stringResource(R.string.app_name), onHome)
			Corner(Alignment.BottomStart, stringResource(R.string.invert), onInvert)
		}
	}
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.Corner(at: Alignment, text: String, onClick: () -> Unit) {
	Box(
		Modifier.align(at).height(Edge).clickable(onClick = onClick).padding(horizontal = Space.s4),
		contentAlignment = Alignment.Center,
	) { Txt(text, size = Type.stepM1, tracked = true) }
}

/** A strip along one side that names the face beyond it and turns the cube there. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.EdgeLabel(dir: Dir, to: FaceId, onTurn: (Dir) -> Unit) {
	val name = faceName(to)
	val describe = stringResource(R.string.edge_turn, name)
	val strip = when (dir) {
		Dir.Up -> Modifier.align(Alignment.TopCenter).padding(horizontal = Edge * 3).fillMaxWidth().height(Edge)
		Dir.Down -> Modifier.align(Alignment.BottomCenter).padding(horizontal = Edge * 3).fillMaxWidth().height(Edge)
		Dir.Left -> Modifier.align(Alignment.CenterStart).padding(vertical = Edge).fillMaxHeight().width(Edge)
		Dir.Right -> Modifier.align(Alignment.CenterEnd).padding(vertical = Edge).fillMaxHeight().width(Edge)
	}
	Box(
		strip.clickable { onTurn(dir) }.clearAndSetSemantics { contentDescription = describe },
		contentAlignment = Alignment.Center,
	) {
		when (dir) {
			Dir.Up -> Txt("↑ $name", size = Type.stepM1, tracked = true)
			Dir.Down -> Txt("↓ $name", size = Type.stepM1, tracked = true)
			Dir.Left -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
				Txt("←", size = Type.stepM1)
				Txt(name, Modifier.vertical(clockwise = false), size = Type.stepM1, tracked = true)
			}
			Dir.Right -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
				Txt("→", size = Type.stepM1)
				Txt(name, Modifier.vertical(clockwise = true), size = Type.stepM1, tracked = true)
			}
		}
	}
}

/** Sets a line of text on its side, taking the space it needs turned. */
private fun Modifier.vertical(clockwise: Boolean) = layout { measurable, constraints ->
	val p = measurable.measure(Constraints(maxWidth = constraints.maxHeight, maxHeight = constraints.maxWidth))
	layout(p.height, p.width) {
		p.placeWithLayer((p.height - p.width) / 2, (p.width - p.height) / 2) {
			rotationZ = if (clockwise) 90f else -90f
		}
	}
}

/** A face's name as the edges and titles show it. */
@Composable
fun faceName(face: FaceId): String = stringResource(
	when (face) {
		FaceId.Home -> R.string.face_home
		FaceId.Apps -> R.string.face_apps
		FaceId.Notes -> R.string.face_notes
		FaceId.Today -> R.string.face_today
		FaceId.Search -> R.string.face_search
		FaceId.Settings -> R.string.face_settings
	},
)

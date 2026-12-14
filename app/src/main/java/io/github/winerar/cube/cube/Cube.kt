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
import androidx.compose.runtime.remember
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

/** The render node's camera unit: Skia's inch of 72 pixels. */
private const val PX_PER_INCH = 72f

/** What a face does in the scene: alone in front, leaving, coming in, or out of sight. */
private enum class Role { Front, Out, In, Hidden }

/** A face's list hands itself to the cube with this, so vertical swipes scroll it first. */
val LocalFaceScroll = staticCompositionLocalOf<(ScrollableState) -> Unit> { {} }

/** Call from a face with a scrolling list. */
@Composable
fun ReportScroll(state: ScrollableState) {
	val report = LocalFaceScroll.current
	SideEffect { report(state) }
}

/**
 * The launcher: six faces on a cube that turns by swipes across the screen and by taps on
 * the edge labels. All six stay composed and measured, so a turn never builds a face on its
 * first frame; only the faces in view are placed, so only they are drawn and touched.
 * During a turn the layers move in the draw phase alone: no recomposition, no layout.
 * `content` draws a face's body; `active` is true only for the face at rest in front, the
 * one that may take focus and open the keyboard.
 */
@Composable
fun Cube(
	state: CubeState,
	onInvert: () -> Unit,
	modifier: Modifier = Modifier,
	content: @Composable (face: FaceId, active: Boolean) -> Unit,
) {
	val palette = LocalPalette.current
	val scope = rememberCoroutineScope()
	val onTurn: (Dir) -> Unit = remember(state) { { dir -> scope.launch { state.turnTo(dir) } } }
	val onHome: () -> Unit = remember(state) { { scope.launch { state.goTo(FaceId.Home) } } }
	Box(
		modifier
			.fillMaxSize()
			.background(palette.bg)
			.swipes(state, scope)
			.graphicsLayer {
				val s = 1f - Turn.pull * sin(PI * state.away).toFloat()
				scaleX = s
				scaleY = s
			},
	) {
		val t = state.turn
		val pos = state.pos
		// how each neighbour will be held once turned to, so its edges are right before it shows
		val near = remember(pos) { Dir.entries.associate { step(pos, it).let { p -> p.face to p } } }
		for (id in FaceId.entries) {
			key(id) {
				val role = when {
					t == null -> if (id == pos.face) Role.Front else Role.Hidden
					id == t.from.face -> Role.Out
					id == t.to.face -> Role.In
					else -> Role.Hidden
				}
				val held = when (role) {
					Role.Front, Role.Out -> pos
					else -> near[id] ?: at(id)
				}
				val layer = when (role) {
					Role.Front -> Modifier
					Role.Hidden -> Modifier.unplaced()
					else -> Modifier.graphicsLayer { place(t!!.dir, role, state.progress) }
				}
				CompositionLocalProvider(LocalFaceScroll provides { state.scrolls[id] = it }) {
					FaceFrame(held, live = role == Role.Front, layer, onTurn, onHome, onInvert) {
						content(id, role == Role.Front)
					}
				}
			}
		}
	}
}

/** Measured (so a lazy list composes its rows ahead) but never placed, so never drawn or touched. */
private fun Modifier.unplaced() = layout { measurable, constraints ->
	measurable.measure(constraints)
	layout(constraints.maxWidth, constraints.maxHeight) {}
}

/**
 * Where a face sits at progress p of a turn. The two faces hinge on their shared edge, which
 * slides across the screen as both swing back 90°, while the whole cube backs away a little:
 * a cube turning around its centre, as on the site, drawn with two flat layers.
 */
private fun GraphicsLayerScope.place(dir: Dir, role: Role, p: Float) {
	if (role == Role.Front) return
	// the side the incoming face comes from
	val (dx, dy) = when (dir) {
		Dir.Right -> 1f to 0f
		Dir.Left -> -1f to 0f
		Dir.Up -> 0f to -1f
		Dir.Down -> 0f to 1f
	}
	val k = if (role == Role.Out) p else p - 1f
	val hinge = if (role == Role.Out) 1f else -1f
	// Compose multiplies this by the density and the render node reads it in 72-px inches
	cameraDistance = Turn.perspective * max(size.width, size.height) / (density * PX_PER_INCH)
	transformOrigin = TransformOrigin(0.5f + 0.5f * dx * hinge, 0.5f + 0.5f * dy * hinge)
	translationX = -dx * size.width * k
	translationY = -dy * size.height * k
	rotationY = -dx * 90f * k
	rotationX = dy * 90f * k
	clip = true
}


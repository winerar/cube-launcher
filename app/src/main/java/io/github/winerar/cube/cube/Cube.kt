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
private val Edge = Space.s6

/** The render node's camera unit: Skia's inch of 72 pixels. */
private const val PX_PER_INCH = 72f

/** What a face does in the scene: shown alone, leaving, or coming in. */
private enum class Role { Front, Out, In }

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
 * the edge labels. Only the faces in view are composed: the front one at rest, the two in a
 * turn while it plays. `content` draws a face's body; `active` is true only for the face at
 * rest in front, which is the one that may take focus and open the keyboard.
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
		val shown = if (t == null) listOf(state.pos to Role.Front) else listOf(t.from to Role.Out, t.to to Role.In)
		for ((held, role) in shown) {
			key(held.face) {
				val layer = if (t == null) Modifier else Modifier.graphicsLayer { place(t.dir, role, state.progress) }
				CompositionLocalProvider(LocalFaceScroll provides { state.scrolls[held.face] = it }) {
					Face(
						held = held,
						live = role == Role.Front,
						modifier = layer,
						onTurn = { dir -> scope.launch { state.turnTo(dir) } },
						onHome = { scope.launch { state.goTo(FaceId.Home) } },
						onInvert = onInvert,
					) { content(held.face, role == Role.Front) }
				}
			}
		}
	}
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

/**
 * Swipes, as on the site: the cube follows the finger, then finishes the turn or springs
 * back. Sideways always turns; up and down turn only once the face's list is at its end.
 * Watched in the Initial pass, so once a swipe is the cube's the face never sees it.
 */
private fun Modifier.swipes(state: CubeState, scope: CoroutineScope) = pointerInput(state) {
	awaitEachGesture {
		val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
		if (state.busy) return@awaitEachGesture
		val slop = viewConfiguration.touchSlop
		var sideways = true
		var claimed = false
		var turning: Turning? = null
		var dir: Dir? = null
		var p = 0f
		while (true) {
			val event = awaitPointerEvent(PointerEventPass.Initial)
			val change = event.changes.firstOrNull { it.id == down.id } ?: break
			if (!change.pressed) {
				val t = turning
				if (claimed) change.consume()
				if (t != null) {
					val speed = p / max(1L, change.uptimeMillis - down.uptimeMillis)
					val arrive = p > Swipe.arriveAt || (p > Swipe.flickAt && speed > Swipe.flickSpeed)
					scope.launch { state.play(t, p, if (arrive) 1f else 0f, Swipe.release) }
				} else if (claimed) {
					state.busy = false
				}
				break
			}
			val dx = change.position.x - down.position.x
			val dy = change.position.y - down.position.y
			if (!claimed) {
				if (hypot(dx, dy) < slop) continue
				sideways = abs(dx) > abs(dy) * Swipe.sideways
				if (!sideways) {
					val list = state.scrolls[state.pos.face]
					val canScroll = list != null && if (dy > 0) list.canScrollBackward else list.canScrollForward
					if (canScroll) return@awaitEachGesture
				}
				claimed = true
				state.busy = true
			}
			change.consume()
			val d = if (sideways) dx else dy
			val next = if (sideways) {
				if (dx < 0) Dir.Right else Dir.Left
			} else {
				if (dy < 0) Dir.Down else Dir.Up
			}
			if (next != dir) {
				dir = next
				turning = state.begin(next)
			}
			p = (abs(d) / if (sideways) size.width else size.height).coerceIn(0f, Swipe.maxShare)
			state.progress = p
			state.away = p
		}
	}
}

/** One face: its frame, four edge labels that turn the cube, two corner captions, and the body. */
@Composable
private fun Face(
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

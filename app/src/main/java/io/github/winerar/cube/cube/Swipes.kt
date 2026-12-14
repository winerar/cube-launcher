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

/**
 * Swipes, as on the site: the cube follows the finger, then finishes the turn or springs
 * back. Sideways always turns; up and down turn only once the face's list is at its end.
 * Watched in the Initial pass, so once a swipe is the cube's the face never sees it.
 */
internal fun Modifier.swipes(state: CubeState, scope: CoroutineScope) = pointerInput(state) {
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


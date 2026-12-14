package io.github.winerar.cube.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit

/** Text as the site sets it: the one font, lowercase, white. */
@Composable
fun Txt(
	text: String,
	modifier: Modifier = Modifier,
	size: TextUnit = Type.step0,
	bold: Boolean = false,
	tracked: Boolean = false,
	tight: Boolean = false,
	oneLine: Boolean = false,
) {
	BasicText(
		text = text.lowercase(),
		modifier = modifier,
		maxLines = if (oneLine) 1 else Int.MAX_VALUE,
		overflow = if (oneLine) TextOverflow.Ellipsis else TextOverflow.Clip,
		style = TextStyle(
			color = LocalPalette.current.fg,
			fontFamily = Mono,
			fontSize = size,
			fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
			letterSpacing = if (tracked) Type.track else if (tight) Type.trackTight else TextUnit.Unspecified,
			lineHeight = size * Type.lh,
		),
	)
}

/**
 * A white alpha mask painted with the ink. The paint is baked into a bitmap once per mask
 * and palette, so drawing it is a plain bitmap draw: no offscreen layer per icon on every
 * frame of a turn.
 */
@Composable
fun InkMask(bitmap: ImageBitmap, brush: Brush, size: Dp = IconSize) {
	val tinted = remember(bitmap, brush) { tint(bitmap, brush) }
	Image(tinted, contentDescription = null, modifier = Modifier.size(size))
}

private fun tint(mask: ImageBitmap, brush: Brush): ImageBitmap {
	val out = ImageBitmap(mask.width, mask.height)
	CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(out), Size(mask.width.toFloat(), mask.height.toFloat())) {
		drawImage(mask)
		drawRect(brush, blendMode = BlendMode.SrcIn)
	}
	out.prepareToDraw()
	return out
}

/** A line icon from a 24-unit path, stroked at the line weight whatever its size. The scaled path is built once per size. */
@Composable
fun LineIcon(d: String, brush: Brush, size: Dp = IconSize) {
	val path = remember(d) { PathParser().parsePathString(d).toPath() }
	Spacer(
		Modifier.size(size).drawWithCache {
			val k = this.size.minDimension / 24f
			val scaled = Path().apply {
				addPath(path)
				transform(Matrix().apply { scale(k, k) })
			}
			val stroke = Stroke(width = Lw.toPx(), cap = StrokeCap.Square, join = StrokeJoin.Miter)
			onDrawBehind { drawPath(scaled, brush, style = stroke) }
		},
	)
}

/** A frame one line thick in the ink, with room around its content: a button. */
@Composable
fun FrameButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
	Box(
		modifier
			.defaultMinSize(minHeight = Space.s7)
			.border(Lw, LocalPalette.current.brush, RectangleShape)
			.clickable(onClick = onClick)
			.padding(horizontal = Space.s4, vertical = Space.s3),
		contentAlignment = Alignment.CenterStart,
	) { Txt(text) }
}

/** One of a set of choices: the picked one is framed. */
@Composable
fun Choice(text: String, picked: Boolean, onClick: () -> Unit) {
	val frame = if (picked) Modifier.border(Lw, LocalPalette.current.brush, RectangleShape) else Modifier
	Box(
		frame.defaultMinSize(minHeight = Space.s7).clickable(onClick = onClick).padding(horizontal = Space.s3, vertical = Space.s2),
		contentAlignment = Alignment.Center,
	) { Txt(text) }
}

/** The last resort for an icon: the first letter in a frame. */
@Composable
fun LetterIcon(letter: String, brush: Brush, size: Dp = IconSize) {
	Box(Modifier.size(size).border(Lw, brush, RectangleShape), contentAlignment = Alignment.Center) {
		Txt(letter, size = Type.step0)
	}
}

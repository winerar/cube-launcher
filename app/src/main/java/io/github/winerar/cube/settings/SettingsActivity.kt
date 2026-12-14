package io.github.winerar.cube.settings

import android.app.Activity
import android.content.ActivityNotFoundException
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowInsets
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import io.github.winerar.cube.BuildConfig
import io.github.winerar.cube.Prefs
import io.github.winerar.cube.R
import io.github.winerar.cube.art.CubeArt
import io.github.winerar.cube.art.Depth
import io.github.winerar.cube.art.Lines
import io.github.winerar.cube.art.PRISM
import io.github.winerar.cube.art.PRISM_INVERTED
import io.github.winerar.cube.wallpaper.Wallpapers
import kotlin.concurrent.thread

/** Space on a 4 dp grid, from the site's tokens. */
private const val S1 = 4
private const val S2 = 8
private const val S4 = 16
private const val S5 = 24

/** The preview takes this share of the screen's height. */
private const val PREVIEW_SHARE = 0.42f

/** Tap targets are at least this tall, in dp. */
private const val TARGET = 48

/** Type sizes in sp, from the site's tokens. */
private const val SMALL = 12f
private const val BODY = 14f
private const val TITLE = 24f

/**
 * The app's one screen: the cube as the wallpaper will show it, the three settings, and
 * the ways to put it on the home and lock screens. Plain views: a screen this small does
 * not need a UI toolkit, and the APK stays a few hundred KB.
 */
class SettingsActivity : Activity() {
	private val prefs by lazy { Prefs(this) }
	private val wallpapers by lazy { Wallpapers(this) }
	private val mono by lazy { resources.getFont(R.font.jetbrains_mono) }
	private val bold by lazy { Typeface.create(mono, 700, false) }
	private var art: CubeArt? = null
	private var preview: CubePreview? = null
	private var status: TextView? = null
	private var scroll: ScrollView? = null

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		render()
	}

	/** Builds the screen for the current theme; called again when the theme changes. */
	private fun render() {
		val art = prefs.art(resources.displayMetrics.density).also { art = it }
		window.decorView.setBackgroundColor(art.page)
		window.insetsController?.setSystemBarsAppearance(
			if (art.inverted) LIGHT_BARS else 0,
			LIGHT_BARS,
		)
		val root = LinearLayout(this).apply {
			orientation = LinearLayout.VERTICAL
			setBackgroundColor(art.page)
		}
		// a choice rebuilds the screen: keep the place it was scrolled to
		val keep = scroll?.scrollY ?: 0
		val scroll = ScrollView(this).apply {
			setBackgroundColor(art.page)
			addView(root)
			setOnApplyWindowInsetsListener { _, insets ->
				val bars = insets.getInsets(WindowInsets.Type.systemBars())
				root.setPadding(dp(S5) + bars.left, dp(S4) + bars.top, dp(S5) + bars.right, dp(S4) + bars.bottom)
				insets
			}
		}
		root.addView(text(getString(R.string.app_name), TITLE, bold))
		preview = CubePreview(this, art, prefs.motion, prefs.taps).also {
			it.contentDescription = getString(R.string.preview_description)
			val height = (resources.displayMetrics.heightPixels * PREVIEW_SHARE).toInt()
			root.addView(it, LinearLayout.LayoutParams(MATCH_PARENT, height))
		}
		root.addView(text(getString(R.string.hint), SMALL))

		root.addView(heading(R.string.look_title))
		root.addView(choice(R.string.lines_title, listOf(R.string.lines_prism, R.string.lines_mono), prefs.lines.ordinal) { prefs.lines = Lines.entries[it] })
		root.addView(choice(R.string.page_title, listOf(R.string.page_black, R.string.page_white), if (prefs.inverted) 1 else 0) { prefs.inverted = it == 1 })
		root.addView(choice(R.string.cube_title, listOf(R.string.cube_solid, R.string.cube_glass), if (prefs.seeThrough) 1 else 0) { prefs.seeThrough = it == 1 })

		root.addView(onOff(R.string.trail_title, prefs.trail) { prefs.trail = it })

		root.addView(heading(R.string.motion_title))
		root.addView(onOff(R.string.turning_title, prefs.turning) { prefs.turning = it })
		root.addView(
			choice(R.string.depth_title, listOf(R.string.depth_still, R.string.depth_float, R.string.depth_bounce), prefs.depth.ordinal) {
				prefs.depth = Depth.entries[it]
			},
		)
		root.addView(onOff(R.string.pages_title, prefs.pages) { prefs.pages = it })
		root.addView(onOff(R.string.taps_title, prefs.taps) { prefs.taps = it })

		root.addView(gap())
		root.addView(button(getString(R.string.set_live)) { openPreview() })
		root.addView(text(getString(R.string.lock_note), SMALL))
		root.addView(button(getString(R.string.set_still)) { setStill() })
		status = text("", SMALL).also { root.addView(it) }
		root.addView(text(getString(R.string.version, BuildConfig.VERSION_NAME), SMALL).apply { alpha = 0.6f })
		setContentView(scroll)
		this.scroll = scroll
		scroll.post { scroll.scrollTo(0, keep) }
	}

	/** A group's name, dimmer, with room above it. */
	private fun heading(title: Int) = text(getString(title), SMALL).apply {
		alpha = 0.6f
		setPadding(0, dp(S5), 0, dp(S2))
	}

	private fun onOff(title: Int, on: Boolean, set: (Boolean) -> Unit) =
		choice(title, listOf(R.string.on, R.string.off), if (on) 0 else 1) { set(it == 0) }

	private fun openPreview() {
		try {
			startActivity(wallpapers.livePreview())
		} catch (_: ActivityNotFoundException) {
			runCatching { startActivity(wallpapers.liveChooser()) }
		}
	}

	private fun setStill() {
		val art = art ?: return
		status?.text = ""
		thread(name = "still-lock") {
			val done = wallpapers.setStillLock(art)
			runOnUiThread { status?.setText(if (done) R.string.still_done else R.string.still_failed) }
		}
	}

	/** A setting: its name, then its choices; the [chosen] one is framed. */
	private fun choice(title: Int, options: List<Int>, chosen: Int, pick: (Int) -> Unit): View =
		LinearLayout(this).apply {
			orientation = LinearLayout.HORIZONTAL
			gravity = Gravity.CENTER_VERTICAL
			minimumHeight = dp(TARGET)
			addView(text(getString(title), BODY), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
			options.forEachIndexed { i, label ->
				addView(
					text(getString(label), BODY).apply {
						gravity = Gravity.CENTER
						minHeight = dp(TARGET)
						setPadding(dp(S2), 0, dp(S2), 0)
						isSelected = i == chosen
						if (i == chosen) background = Frame(art!!, resources.displayMetrics.density) else alpha = 0.6f
						setOnClickListener {
							pick(i)
							render()
						}
					},
					LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
						marginStart = dp(S1)
						topMargin = dp(S1 / 2)
						bottomMargin = dp(S1 / 2)
					},
				)
			}
		}

	/** An action: framed text, the whole width. */
	private fun button(label: String, onClick: () -> Unit): View =
		text(label, BODY).apply {
			gravity = Gravity.CENTER_VERTICAL
			minHeight = dp(TARGET)
			setPadding(dp(S4), 0, dp(S4), 0)
			background = Frame(art!!, resources.displayMetrics.density)
			setOnClickListener { onClick() }
		}.also {
			it.layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(S2); bottomMargin = dp(S2) }
		}

	private fun text(value: String, size: Float, face: Typeface = mono) = TextView(this).apply {
		text = value
		typeface = face
		setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
		setTextColor(art!!.ink)
		setLineSpacing(0f, 1.4f)
	}

	private fun gap() = View(this).apply { layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, dp(S4)) }

	private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

	private companion object {
		const val LIGHT_BARS = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
			android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
	}
}

/** The site's frame: a 1-unit line around the box, in the prism or the plain ink. */
private class Frame(art: CubeArt, density: Float) : Drawable() {
	private val colors = if (art.inverted) PRISM_INVERTED else PRISM
	private val prism = art.lines == Lines.Prism
	private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
		style = Paint.Style.STROKE
		color = art.ink
		strokeWidth = density
	}

	override fun onBoundsChange(bounds: Rect) {
		if (prism) {
			paint.shader = LinearGradient(
				bounds.left.toFloat(), bounds.top.toFloat(), bounds.right.toFloat(), bounds.bottom.toFloat(),
				colors, null, Shader.TileMode.CLAMP,
			)
		}
	}

	override fun draw(canvas: Canvas) {
		val inset = paint.strokeWidth / 2
		val b = bounds
		canvas.drawRect(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset, paint)
	}

	override fun setAlpha(alpha: Int) {
		paint.alpha = alpha
	}

	override fun setColorFilter(colorFilter: ColorFilter?) {
		paint.colorFilter = colorFilter
	}

	@Deprecated("Deprecated in Java", ReplaceWith("PixelFormat.TRANSLUCENT", "android.graphics.PixelFormat"))
	override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

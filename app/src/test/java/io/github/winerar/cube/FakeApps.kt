package io.github.winerar.cube

import android.content.ComponentName
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.ShapeDrawable
import android.graphics.drawable.shapes.OvalShape
import android.graphics.drawable.shapes.RectShape
import android.os.Process
import io.github.winerar.cube.icons.AppEntry
import io.github.winerar.cube.icons.entryFor

/** Made-up apps for screenshot tests: shapes stand in for real icons, which only the phone has. */
fun fakeApps(): List<AppEntry> = listOf(
	Triple("cámara", "com.android.camera", true),
	Triple("calendar", "com.xiaomi.calendar", true),
	Triple("firefox", "org.mozilla.firefox", true),
	Triple("mercado pago", "com.mercadopago.wallet", false),
	Triple("monisto", "app.monisto", false),
	Triple("notes", "com.miui.notes", true),
	Triple("spotify", "com.spotify.music", true),
	Triple("telegram", "org.telegram.messenger", true),
	Triple("uber", "com.ubercab", false),
	Triple("whatsapp", "com.whatsapp", true),
	Triple("2gis", "ru.dublgis.dgismobile", false),
).map { (label, pkg, hasMono) ->
	val fg = ShapeDrawable(OvalShape()).apply { paint.color = android.graphics.Color.WHITE }
	val mono = if (hasMono) ShapeDrawable(RectShape()).apply { paint.color = android.graphics.Color.WHITE } else null
	val icon = AdaptiveIconDrawable(ColorDrawable(android.graphics.Color.RED), fg, mono)
	entryFor(label, ComponentName(pkg, "$pkg.Main"), Process.myUserHandle(), icon, 88, 3)
}.sortedBy { it.label }

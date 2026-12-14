package io.github.winerar.cube.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import java.time.LocalDateTime

/** The battery as the home face shows it. */
data class Battery(val percent: Int, val charging: Boolean)

/**
 * The time, updated by the system's minute tick (and on clock or zone changes) rather
 * than by a timer: nothing runs between minutes, nothing runs while the screen is off.
 */
@Composable
fun rememberMinute(): State<LocalDateTime> {
	val context = LocalContext.current
	val now = remember { mutableStateOf(LocalDateTime.now()) }
	DisposableEffect(context) {
		val filter = IntentFilter().apply {
			addAction(Intent.ACTION_TIME_TICK)
			addAction(Intent.ACTION_TIME_CHANGED)
			addAction(Intent.ACTION_TIMEZONE_CHANGED)
		}
		val receiver = context.listen(filter) { now.value = LocalDateTime.now() }
		now.value = LocalDateTime.now()
		onDispose { context.unregisterReceiver(receiver) }
	}
	return now
}

/** The battery level and whether it charges, from the system's sticky broadcast. */
@Composable
fun rememberBattery(): State<Battery?> {
	val context = LocalContext.current
	val battery = remember { mutableStateOf<Battery?>(null) }
	DisposableEffect(context) {
		val receiver = context.listen(IntentFilter(Intent.ACTION_BATTERY_CHANGED)) { battery.value = batteryOf(it) }
		onDispose { context.unregisterReceiver(receiver) }
	}
	return battery
}

/** System broadcasts reach a not-exported receiver; nothing else can. */
private fun Context.listen(filter: IntentFilter, onIntent: (Intent) -> Unit): BroadcastReceiver {
	val receiver = object : BroadcastReceiver() {
		override fun onReceive(c: Context, i: Intent) = onIntent(i)
	}
	ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)?.let(onIntent)
	return receiver
}

private fun batteryOf(i: Intent): Battery? {
	val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
	val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
	if (level < 0 || scale <= 0) return null
	val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
	val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
	return Battery(level * 100 / scale, charging)
}

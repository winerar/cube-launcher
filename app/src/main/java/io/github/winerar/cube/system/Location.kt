package io.github.winerar.cube.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import io.github.winerar.cube.data.today.Place
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/** A last known position older than this is asked for again. */
private const val STALE_MS = 3 * 60 * 60 * 1000L

/** How long to wait for a new position, or for a place name. */
private const val WAIT_MS = 10_000L

/**
 * Where the phone is, roughly, for the weather. Coarse location only, asked for when the
 * today face opens: the last position the phone already knows (free), else one fresh fix.
 * Never tracks. Plain LocationManager and Geocoder: no Play services library.
 */
class LocationSource(private val context: Context) {
	private val manager = context.getSystemService(LocationManager::class.java)

	fun allowed(): Boolean =
		context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

	/** The phone's place, rounded to about a kilometre and named; null if unknown or not allowed. */
	suspend fun current(locale: Locale, here: String): Place? {
		if (!allowed()) return null
		val fix = lastKnown()?.takeIf { System.currentTimeMillis() - it.time < STALE_MS } ?: fresh() ?: lastKnown()
		fix ?: return null
		val spot = Place(here, fix.latitude, fix.longitude).rounded()
		return spot.copy(name = nameOf(spot, locale) ?: here)
	}

	@Suppress("MissingPermission") // checked in allowed()
	private fun lastKnown(): Location? =
		manager.getProviders(true).mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }

	@Suppress("MissingPermission") // checked in allowed()
	private suspend fun fresh(): Location? {
		val provider = listOf(LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER)
			.firstOrNull { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) } ?: return null
		return withTimeoutOrNull(WAIT_MS) {
			suspendCancellableCoroutine { cont ->
				val cancel = CancellationSignal()
				cont.invokeOnCancellation { cancel.cancel() }
				runCatching {
					manager.getCurrentLocation(provider, cancel, context.mainExecutor) { cont.resume(it) }
				}.onFailure { cont.resume(null) }
			}
		}
	}

	/** The town's name in the interface language, from the system geocoder; null if it has none. */
	private suspend fun nameOf(p: Place, locale: Locale): String? {
		if (!Geocoder.isPresent()) return null
		return withTimeoutOrNull(WAIT_MS) {
			suspendCancellableCoroutine { cont ->
				val listener = object : Geocoder.GeocodeListener {
					override fun onGeocode(addresses: MutableList<Address>) =
						cont.resume(addresses.firstOrNull()?.let { it.locality ?: it.subAdminArea ?: it.adminArea })
					override fun onError(message: String?) = cont.resume(null)
				}
				runCatching { Geocoder(context, locale).getFromLocation(p.lat, p.lon, 1, listener) }
					.onFailure { cont.resume(null) }
			}
		}?.lowercase(locale)
	}
}

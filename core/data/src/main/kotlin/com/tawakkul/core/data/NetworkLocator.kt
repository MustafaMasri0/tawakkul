package com.tawakkul.core.data

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.content.Context
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.annotation.RequiresPermission
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.tawakkul.core.prayertimes.Coordinates
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.math.round
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

internal class NetworkLocator @Inject constructor(@param:ApplicationContext private val context: Context) : Locator {
    override suspend fun locate(): Coordinates? {
        val manager = context.getSystemService(LocationManager::class.java)
        return if (
            ContextCompat.checkSelfPermission(context, ACCESS_COARSE_LOCATION) == PERMISSION_GRANTED &&
            LocationManagerCompat.isLocationEnabled(manager)
        ) {
            val found = manager.current() ?: manager.lastKnown()
            found?.let { Coordinates(it.latitude.rounded(), it.longitude.rounded()) }
        } else {
            null
        }
    }

    @RequiresPermission(ACCESS_COARSE_LOCATION)
    private suspend fun LocationManager.current(): Location? {
        val provider = Providers.firstOrNull(allProviders::contains) ?: return null
        return withTimeoutOrNull(TIMEOUT_MILLIS) {
            suspendCancellableCoroutine { continuation ->
                val cancellation = CancellationSignal()
                continuation.invokeOnCancellation { cancellation.cancel() }
                LocationManagerCompat.getCurrentLocation(this@current, provider, cancellation, Runnable::run) {
                    continuation.resume(it)
                }
            }
        }
    }

    @RequiresPermission(ACCESS_COARSE_LOCATION)
    private fun LocationManager.lastKnown(): Location? = Providers
        .filter(allProviders::contains)
        .mapNotNull { getLastKnownLocation(it) }
        .filter { SystemClock.elapsedRealtimeNanos() - it.elapsedRealtimeNanos <= RECENT_NANOS }
        .maxByOrNull(Location::getElapsedRealtimeNanos)

    private fun Double.rounded() = round(this * HUNDREDTHS) / HUNDREDTHS

    private companion object {
        const val TIMEOUT_MILLIS = 20_000L
        const val HUNDREDTHS = 100
        val RECENT_NANOS: Long = Duration.ofMinutes(30).toNanos()

        val Providers = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER)
        } else {
            listOf(LocationManager.NETWORK_PROVIDER)
        }
    }
}

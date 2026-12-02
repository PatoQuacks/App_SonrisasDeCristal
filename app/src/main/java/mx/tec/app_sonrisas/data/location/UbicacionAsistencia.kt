package mx.tec.app_sonrisas.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import mx.tec.app_sonrisas.data.model.SucursalPerfil
import kotlin.coroutines.resume

private const val RADIO_ESTANCIA_METROS = 100f
private const val ESPERA_UBICACION_MS = 15_000L

enum class EstadoUbicacionAsistencia {
    SIN_VERIFICAR,
    VERIFICANDO,
    DENTRO,
    FUERA,
    IMPRECISA,
    SIN_PERMISO,
    DESACTIVADA,
    NO_DISPONIBLE,
    SUCURSAL_SIN_COORDENADAS,
}

class UbicacionAsistencia(context: Context) {
    private val contexto = context.applicationContext

    fun tienePermisoPreciso(): Boolean =
        ContextCompat.checkSelfPermission(contexto, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    suspend fun verificar(sucursal: SucursalPerfil?): EstadoUbicacionAsistencia {
        val latitud = sucursal?.latitud
        val longitud = sucursal?.longitud
        if (latitud == null || longitud == null || latitud !in -90.0..90.0 || longitud !in -180.0..180.0) {
            return EstadoUbicacionAsistencia.SUCURSAL_SIN_COORDENADAS
        }
        if (!tienePermisoPreciso()) return EstadoUbicacionAsistencia.SIN_PERMISO

        val manager = contexto.getSystemService(LocationManager::class.java)
            ?: return EstadoUbicacionAsistencia.NO_DISPONIBLE
        if (!LocationManagerCompat.isLocationEnabled(manager)) return EstadoUbicacionAsistencia.DESACTIVADA
        if (!manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) return EstadoUbicacionAsistencia.NO_DISPONIBLE

        return try {
            val ubicacion = lecturaReciente(manager)
            when {
                !tienePermisoPreciso() -> EstadoUbicacionAsistencia.SIN_PERMISO
                !LocationManagerCompat.isLocationEnabled(manager) -> EstadoUbicacionAsistencia.DESACTIVADA
                ubicacion == null -> EstadoUbicacionAsistencia.NO_DISPONIBLE
                !ubicacion.hasAccuracy() -> EstadoUbicacionAsistencia.IMPRECISA
                else -> {
                    val distancia = FloatArray(1)
                    Location.distanceBetween(
                        ubicacion.latitude,
                        ubicacion.longitude,
                        latitud,
                        longitud,
                        distancia,
                    )
                    evaluarDistancia(distancia[0], ubicacion.accuracy)
                }
            }
        } catch (_: SecurityException) {
            EstadoUbicacionAsistencia.SIN_PERMISO
        } catch (_: IllegalArgumentException) {
            EstadoUbicacionAsistencia.NO_DISPONIBLE
        }
    }

    @SuppressLint("MissingPermission") // verificar comprueba el permiso antes de solicitar la lectura.
    private suspend fun lecturaReciente(manager: LocationManager): Location? =
        withTimeoutOrNull(ESPERA_UBICACION_MS) {
            val inicio = SystemClock.elapsedRealtimeNanos()
            suspendCancellableCoroutine { continuacion ->
                val listener = object : LocationListenerCompat {
                    override fun onLocationChanged(location: Location) {
                        if (location.elapsedRealtimeNanos >= inicio) terminar(location)
                    }

                    override fun onProviderDisabled(provider: String) {
                        terminar(null)
                    }

                    private fun terminar(location: Location?) {
                        manager.removeUpdates(this)
                        if (continuacion.isActive) continuacion.resume(location)
                    }
                }
                manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0L, 0f, listener, Looper.getMainLooper())
                continuacion.invokeOnCancellation { manager.removeUpdates(listener) }
            }
        }
}

internal fun evaluarDistancia(distancia: Float, precision: Float): EstadoUbicacionAsistencia = when {
    !distancia.isFinite() || !precision.isFinite() || precision < 0f -> EstadoUbicacionAsistencia.IMPRECISA
    distancia + precision <= RADIO_ESTANCIA_METROS -> EstadoUbicacionAsistencia.DENTRO
    distancia - precision > RADIO_ESTANCIA_METROS -> EstadoUbicacionAsistencia.FUERA
    else -> EstadoUbicacionAsistencia.IMPRECISA
}

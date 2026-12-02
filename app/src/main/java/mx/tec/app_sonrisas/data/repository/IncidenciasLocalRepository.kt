package mx.tec.app_sonrisas.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import java.io.File
import java.time.LocalDate

data class AmbitoIncidenciasLocal(val usuarioId: Int, val sucursalId: Int?)

data class DetalleIncidenciaLocal(val descripcion: String, val fecha: LocalDate)

class IncidenciasLocalRepository(private val dataStore: DataStore<Preferences>) {
    constructor(contexto: Context) : this(AlmacenIncidenciasLocal.obtener(contexto.applicationContext))

    suspend fun guardar(
        ambito: AmbitoIncidenciasLocal,
        id: Int,
        detalle: DetalleIncidenciaLocal,
    ) {
        val prefijo = prefijo(ambito, id)
        dataStore.edit { datos ->
            datos[stringPreferencesKey("${prefijo}_descripcion")] = detalle.descripcion
            datos[longPreferencesKey("${prefijo}_fecha")] = detalle.fecha.toEpochDay()
        }
    }

    suspend fun obtener(
        ambito: AmbitoIncidenciasLocal,
        ids: List<Int>,
    ): Map<Int, DetalleIncidenciaLocal> {
        if (ids.isEmpty()) return emptyMap()
        val datos = dataStore.data.first()
        return buildMap {
            for (id in ids) {
                val prefijo = prefijo(ambito, id)
                val descripcion = datos[stringPreferencesKey("${prefijo}_descripcion")]
                val dia = datos[longPreferencesKey("${prefijo}_fecha")]
                if (descripcion != null && dia != null) {
                    put(id, DetalleIncidenciaLocal(descripcion, LocalDate.ofEpochDay(dia)))
                }
            }
        }
    }

    private fun prefijo(ambito: AmbitoIncidenciasLocal, id: Int) =
        "incidencia_${ambito.usuarioId}_${ambito.sucursalId}_$id"
}

private object AlmacenIncidenciasLocal {
    private var instancia: DataStore<Preferences>? = null

    @Synchronized
    fun obtener(contexto: Context): DataStore<Preferences> =
        instancia ?: PreferenceDataStoreFactory.create {
            File(contexto.noBackupFilesDir, "incidencias_local.preferences_pb")
        }.also { instancia = it }
}

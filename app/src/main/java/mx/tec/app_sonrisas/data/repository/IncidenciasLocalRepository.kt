package mx.tec.app_sonrisas.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import java.io.File

data class AmbitoIncidenciasLocal(val usuarioId: Int, val sucursalId: Int?)

class IncidenciasLocalRepository(private val dataStore: DataStore<Preferences>) {
    constructor(contexto: Context) : this(AlmacenIncidenciasLocal.obtener(contexto.applicationContext))

    suspend fun obtenerDescripciones(
        ambito: AmbitoIncidenciasLocal,
        ids: List<Int>,
    ): Map<Int, String> {
        if (ids.isEmpty()) return emptyMap()
        val datos = dataStore.data.first()
        return buildMap {
            for (id in ids) {
                val clave = stringPreferencesKey(
                    "incidencia_${ambito.usuarioId}_${ambito.sucursalId}_${id}_descripcion",
                )
                val descripcion = datos[clave]
                if (!descripcion.isNullOrBlank()) {
                    put(id, descripcion)
                }
            }
        }
    }
}

private object AlmacenIncidenciasLocal {
    private var instancia: DataStore<Preferences>? = null

    @Synchronized
    fun obtener(contexto: Context): DataStore<Preferences> =
        instancia ?: PreferenceDataStoreFactory.create {
            File(contexto.noBackupFilesDir, "incidencias_local.preferences_pb")
        }.also { instancia = it }
}

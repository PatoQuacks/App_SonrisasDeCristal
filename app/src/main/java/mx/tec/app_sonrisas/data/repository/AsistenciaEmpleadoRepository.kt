package mx.tec.app_sonrisas.data.repository

import kotlinx.serialization.json.JsonObject
import mx.tec.app_sonrisas.data.model.RegistroAsistenciaPersonal
import mx.tec.app_sonrisas.data.model.TurnoPersonal
import mx.tec.app_sonrisas.data.remote.ApiService
import mx.tec.app_sonrisas.data.remote.RetrofitClient
import java.time.LocalDate

const val DIAS_HISTORIAL_PERSONAL = 7

class AsistenciaEmpleadoRepository(
    private val api: ApiService = RetrofitClient.api,
) {
    suspend fun obtenerTurno(token: String): TurnoPersonal? =
        api.turnoPersonal("Bearer $token").data.turno

    suspend fun obtenerAsistencia(
        token: String,
        fecha: LocalDate? = null,
    ): List<RegistroAsistenciaPersonal> =
        api.asistenciaPersonal("Bearer $token", fecha?.toString()).data.registros

    suspend fun obtenerRegistroAnterior(
        token: String,
        fecha: LocalDate,
    ): List<RegistroAsistenciaPersonal> {
        // La ruta /attendance/me solo devuelve registros de una fecha.
        for (dias in 1L..DIAS_HISTORIAL_PERSONAL.toLong()) {
            val registros = obtenerAsistencia(token, fecha.minusDays(dias))
            if (registros.isNotEmpty()) return registros
        }
        return emptyList()
    }

    suspend fun registrarEntrada(token: String): RegistroAsistenciaPersonal =
        api.registrarEntradaPersonal("Bearer $token", JsonObject(emptyMap())).data.registro

    suspend fun registrarSalida(token: String): RegistroAsistenciaPersonal =
        api.registrarSalidaPersonal("Bearer $token", JsonObject(emptyMap())).data.registro
}

package mx.tec.app_sonrisas.data.repository

import kotlinx.coroutines.flow.Flow
import mx.tec.app_sonrisas.data.local.AsistenciaDao
import mx.tec.app_sonrisas.data.local.AsistenciaLocal
import mx.tec.app_sonrisas.data.local.EmpleadoDao
import mx.tec.app_sonrisas.data.local.EmpleadoLocal
import mx.tec.app_sonrisas.data.remote.ApiService
import java.io.IOException
import java.time.OffsetDateTime
import java.time.ZoneOffset

class AsistenciaOfflineRepository(
    private val empleadoDao: EmpleadoDao,
    private val asistenciaDao: AsistenciaDao,
    private val api: ApiService
) {
    val empleados: Flow<List<EmpleadoLocal>> = empleadoDao.obtenerTodos()
    val pendientesCount: Flow<Int> = asistenciaDao.contarPendientes()

    fun asistenciasPorFecha(workDate: String): Flow<List<AsistenciaLocal>> =
        asistenciaDao.obtenerPorFecha(workDate)

    suspend fun guardarEmpleadosLocales(empleados: List<EmpleadoLocal>) {
        empleadoDao.insertarTodos(empleados)
    }

    // Guarda asistencias que ya vienen del servidor (sync = true)
    suspend fun guardarAsistenciasDelServidor(asistencias: List<AsistenciaLocal>) {
        asistenciaDao.insertarTodas(asistencias.map { it.copy(sync = true) })
    }

    // 1. Tomar asistencia offline/online: SIEMPRE guarda primero en Room con sync = false
    suspend fun tomarAsistencia(
        employeeId: Int,
        status: String,
        registeredBy: Int?,
        workDate: String,
        reason: String? = null
    ) {
        val ahoraIso = OffsetDateTime.now(ZoneOffset.UTC).toString()
        asistenciaDao.insertar(
            AsistenciaLocal(
                employeeId = employeeId,
                status = status,
                registeredBy = registeredBy,
                registeredAt = ahoraIso,
                occurredAt = ahoraIso,
                workDate = workDate,
                reason = reason,
                sync = false
            )
        )
    }

    // 2. Con señal: sube las que tienen sync = 0 y las marca con sync = 1
    suspend fun enviarPendientes(
        enviarUno: suspend (AsistenciaLocal) -> Int? // devuelve el serverId asignado por la API
    ) {
        try {
            for (asistencia in asistenciaDao.pendientes()) {
                val serverId = enviarUno(asistencia)
                asistenciaDao.marcarSincronizada(asistencia.clientUuid, serverId)
            }
        } catch (e: IOException) {
            // Sin internet: se quedan con sync = 0 para el siguiente intento
        }
    }
}

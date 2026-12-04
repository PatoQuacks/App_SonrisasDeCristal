package mx.tec.app_sonrisas.data.repository

import kotlinx.coroutines.flow.Flow
import mx.tec.app_sonrisas.data.local.AsistenciaDao
import mx.tec.app_sonrisas.data.local.AsistenciaLocal
import mx.tec.app_sonrisas.data.local.EmpleadoDao
import mx.tec.app_sonrisas.data.local.EmpleadoLocal
import mx.tec.app_sonrisas.data.model.SyncItemRequest
import mx.tec.app_sonrisas.data.model.SyncRequest
import mx.tec.app_sonrisas.data.remote.ApiService
import java.io.IOException
import java.time.OffsetDateTime
import java.time.ZoneOffset

class AsistenciaOfflineRepository(
    private val empleadoDao: EmpleadoDao,
    private val asistenciaDao: AsistenciaDao,
    private val api: ApiService
) {
    private fun bearer(token: String): String =
        if (token.startsWith("Bearer ")) token else "Bearer $token"

    val empleados: Flow<List<EmpleadoLocal>> = empleadoDao.obtenerTodos()
    val pendientesCount: Flow<Int> = asistenciaDao.contarPendientes()

    fun asistenciasPorFecha(workDate: String): Flow<List<AsistenciaLocal>> =
        asistenciaDao.obtenerPorFecha(workDate)

    suspend fun guardarEmpleadosLocales(empleados: List<EmpleadoLocal>) {
        empleadoDao.insertarTodos(empleados)
    }

    suspend fun sincronizarEmpleados(token: String, sucursalId: Int? = null): Boolean {
        return try {
            val response = api.enlistarEmpleados(
                auth = bearer(token),
                sucursalId = sucursalId
            )
            val locales = response.data?.employees.orEmpty().map { emp ->
                EmpleadoLocal(
                    id = emp.id,
                    nombre = emp.name,
                    trabajo = emp.occupation?.takeIf { it.isNotBlank() } ?: "Sin puesto asignado",
                    sucursalId = emp.subsidiaryId
                )
            }
            if (locales.isNotEmpty()) {
                empleadoDao.insertarTodos(locales)
            }
            true
        } catch (e: IOException) {
            false
        } catch (e: Exception) {
            false
        }
    }

    suspend fun guardarAsistenciasDelServidor(asistencias: List<AsistenciaLocal>) {
        asistenciaDao.insertarTodas(asistencias.map { it.copy(sync = true) })
    }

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

    suspend fun enviarPendientes(token: String): Int {
        val pendientes = asistenciaDao.pendientes()
        if (pendientes.isEmpty()) return 0

        val items = pendientes.map { a ->
            SyncItemRequest(
                clientUuid = a.clientUuid,
                type = "attendance",
                employeeId = a.employeeId,
                status = a.status,
                occurredAt = a.occurredAt,
                workDate = a.workDate,
                reason = a.reason
            )
        }

        return try {
            val response = api.sincronizarAsistencias(
                auth = bearer(token),
                body = SyncRequest(items)
            )
            val results = response.data?.results.orEmpty()
            var sincronizadas = 0
            for (res in results) {
                if (!res.status.equals("rejected", ignoreCase = true)) {
                    asistenciaDao.marcarSincronizada(
                        clientUuid = res.clientUuid,
                        serverId = res.data?.attendance?.id
                    )
                    sincronizadas++
                }
            }
            sincronizadas
        } catch (e: IOException) {
            0
        } catch (e: Exception) {
            0
        }
    }
}

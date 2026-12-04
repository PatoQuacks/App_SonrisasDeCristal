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
import java.time.Instant
import java.util.UUID

class AsistenciaOfflineRepository(
    private val empleadoDao: EmpleadoDao,
    private val asistenciaDao: AsistenciaDao,
    private val api: ApiService
) {
    private fun bearer(token: String): String =
        if (token.startsWith("Bearer ")) token else "Bearer $token"

    val empleados: Flow<List<EmpleadoLocal>> = empleadoDao.obtenerTodos()
    val pendientesCount: Flow<Int> = asistenciaDao.contarPendientes()

    fun empleadosPorSucursal(sucursalId: Int): Flow<List<EmpleadoLocal>> =
        empleadoDao.obtenerPorSucursal(sucursalId)

    fun buscarEmpleadosPorSucursal(sucursalId: Int, texto: String): Flow<List<EmpleadoLocal>> =
        empleadoDao.buscarPorSucursal(sucursalId, texto)

    fun empleadosPorSucursalYTurno(sucursalId: Int, scheduleId: Int): Flow<List<EmpleadoLocal>> =
        empleadoDao.obtenerPorSucursalYTurno(sucursalId, scheduleId)

    suspend fun limpiarSesionLocal() {
        empleadoDao.limpiarTodos()
        val hoy = java.time.LocalDate.now().toString()
        asistenciaDao.limpiarSincronizadasAnteriores(hoy)
    }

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
                    sucursalId = emp.subsidiaryId,
                    scheduleId = emp.scheduleId,
                    roomId = emp.roomId
                )
            }
            if (sucursalId != null) {
                // empleadoDao.eliminarPorSucursal(sucursalId) // Descomentar cuando agreguemos el eliminar en el DAO de nuevo
            }
            if (locales.isNotEmpty()) {
                empleadoDao.insertarTodos(locales)
            }
            true
        } catch (e: IOException) {
            false
        } catch (e: Exception) {
            android.util.Log.e("SYNC_ROOM", "Error bajando empleados", e)
            false
        }
    }

    suspend fun guardarAsistenciasDelServidor(asistencias: List<AsistenciaLocal>) {
        asistenciaDao.insertarTodas(asistencias.map { it.copy(sync = true) })
    }

    private val formatoLocal = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX")
    private val formatoUtc = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'+00:00'")

    private fun ahoraLocal(zona: java.time.ZoneId = java.time.ZoneId.systemDefault()): String =
        java.time.OffsetDateTime.now(zona).format(formatoLocal)

    private fun ahoraUtc(): String =
        java.time.OffsetDateTime.now(java.time.ZoneOffset.UTC).format(formatoUtc)

    suspend fun tomarAsistencia(
        employeeId: Int,
        status: String,
        registeredBy: Int?,
        workDate: String,
        reason: String? = null,
        zona: java.time.ZoneId = java.time.ZoneId.systemDefault()
    ) {
        val esSalida = status.equals("EXITED", ignoreCase = true)
        val existente = if (esSalida) {
            asistenciaDao.obtenerSalidaPorEmpleadoYFecha(employeeId, workDate)
        } else {
            asistenciaDao.obtenerEntradaPorEmpleadoYFecha(employeeId, workDate)
        }

        val occurredAt = ahoraLocal(zona)
        val registeredAt = ahoraUtc()

        if (existente != null) {
            asistenciaDao.actualizar(
                existente.copy(
                    status = status,
                    registeredBy = registeredBy,
                    registeredAt = registeredAt,
                    occurredAt = occurredAt,
                    reason = reason,
                    sync = false
                )
            )
        } else {
            asistenciaDao.insertar(
                AsistenciaLocal(
                    clientUuid = UUID.randomUUID().toString(),
                    employeeId = employeeId,
                    status = status,
                    registeredBy = registeredBy,
                    registeredAt = registeredAt,
                    occurredAt = occurredAt,
                    workDate = workDate,
                    reason = reason,
                    sync = false
                )
            )
        }
    }

    suspend fun enviarPendientes(token: String): Int {
        val pendientes = asistenciaDao.pendientes()
            .sortedBy {
                kotlin.runCatching { java.time.OffsetDateTime.parse(it.occurredAt).toInstant() }
                    .getOrNull()
            }
        if (pendientes.isEmpty()) return 0

        val items = pendientes.map { a ->
            val esSalida = a.status.equals("EXITED", ignoreCase = true)
            SyncItemRequest(
                type = if (esSalida) "attendance_exit" else "attendance",
                employeeId = a.employeeId,
                status = a.status,
                reason = a.reason?.takeIf { it.isNotBlank() },
                occurredAt = a.occurredAt,
                clientUuid = a.clientUuid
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
                val yaExisteEnServidor = res.error?.code.equals("CONFLICT", ignoreCase = true)
                if (res.status.equals("rejected", true) && !yaExisteEnServidor) {
                    android.util.Log.w("SYNC_ROOM", "Rechazada ${res.clientUuid}: ${res.error?.code} ${res.error?.message}")
                }
                if (!res.status.equals("rejected", ignoreCase = true) || yaExisteEnServidor) {
                    asistenciaDao.marcarSincronizada(
                        clientUuid = res.clientUuid,
                        serverId = res.data?.attendance?.id
                    )
                    sincronizadas++
                }
            }
            android.util.Log.d("SYNC_ROOM", "Enviados=${items.size}, Sincronizados=$sincronizadas")
            sincronizadas
        } catch (e: IOException) {
            0
        } catch (e: Exception) {
            android.util.Log.e("SYNC_ROOM", "Error en POST /sync", e)
            0
        }
    }
}

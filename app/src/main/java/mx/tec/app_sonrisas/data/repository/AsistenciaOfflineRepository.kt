package mx.tec.app_sonrisas.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import mx.tec.app_sonrisas.data.local.AsistenciaDao
import mx.tec.app_sonrisas.data.local.AsistenciaLocal
import mx.tec.app_sonrisas.data.local.EmpleadoDao
import mx.tec.app_sonrisas.data.local.EmpleadoLocal
import mx.tec.app_sonrisas.data.model.SyncItemRequest
import mx.tec.app_sonrisas.data.model.SyncRequest
import mx.tec.app_sonrisas.data.remote.ApiService
import java.io.IOException
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

data class ResultadoSync(
    val enviados: Int = 0,
    val sincronizados: Int = 0,
    val conflictos: Int = 0,
    val rechazados: Int = 0,
    val errorRed: Boolean = false
)

class AsistenciaOfflineRepository(
    private val empleadoDao: EmpleadoDao,
    private val asistenciaDao: AsistenciaDao,
    private val api: ApiService
) {
    companion object {
        // Compartido entre ViewModels/repos para impedir dos POST /sync simultáneos
        private val syncMutex = Mutex()
    }

    private fun bearer(token: String): String =
        if (token.startsWith("Bearer ")) token else "Bearer $token"

    val empleados: Flow<List<EmpleadoLocal>> = empleadoDao.obtenerTodos()
    val pendientesCount: Flow<Int> = asistenciaDao.contarPendientes()

    fun pendientesCount(usuarioId: Int?): Flow<Int> =
        if (usuarioId == null) flowOf(0) else asistenciaDao.contarPendientesDe(usuarioId)

    fun empleadosPorSucursal(sucursalId: Int): Flow<List<EmpleadoLocal>> =
        empleadoDao.obtenerPorSucursal(sucursalId)

    fun buscarEmpleadosPorSucursal(sucursalId: Int, texto: String): Flow<List<EmpleadoLocal>> =
        empleadoDao.buscarPorSucursal(sucursalId, texto)

    fun empleadosPorSucursalYTurno(sucursalId: Int, scheduleId: Int): Flow<List<EmpleadoLocal>> =
        empleadoDao.obtenerPorSucursalYTurno(sucursalId, scheduleId)

    suspend fun limpiarSesionLocal() {
        empleadoDao.limpiarTodos()
        asistenciaDao.limpiarSincronizadas() // conserva siempre los sync = 0
    }

    suspend fun limpiarHistorialAnterior(hoy: String = LocalDate.now().toString()) {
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
            val lista = response.data?.employees ?: return false
            val locales = lista.map { emp ->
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
                empleadoDao.reemplazarPorSucursal(sucursalId, locales)
            } else if (locales.isNotEmpty()) {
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

    suspend fun guardarAsistenciasDelServidor(remotas: List<AsistenciaLocal>) {
        for (remota in remotas) {
            val esSalida = remota.status.equals("EXITED", ignoreCase = true)
            val local = if (esSalida) {
                asistenciaDao.obtenerSalidaPorEmpleadoYFecha(remota.employeeId, remota.workDate)
            } else {
                asistenciaDao.obtenerEntradaPorEmpleadoYFecha(remota.employeeId, remota.workDate)
            }
            when {
                local == null -> asistenciaDao.insertar(remota)
                !local.sync -> Unit // Hay un cambio offline pendiente: no lo pisamos
                else -> asistenciaDao.actualizar(
                    local.copy(
                        serverId = remota.serverId ?: local.serverId,
                        status = remota.status,
                        registeredBy = remota.registeredBy ?: local.registeredBy,
                        registeredAt = remota.registeredAt,
                        occurredAt = remota.occurredAt,
                        reason = remota.reason,
                        sync = true
                    )
                )
            }
        }
    }

    private fun normalizarStatusApi(raw: String): String = when (raw.uppercase()) {
        "PRESENTE", "ON_TIME" -> "ON_TIME"
        "TARDANZA", "LATE" -> "LATE"
        "AUSENTE", "ABSENT" -> "ABSENT"
        "SALIDA", "EXITED" -> "EXITED"
        else -> raw.uppercase()
    }

    suspend fun descargarAsistenciasDeHoy(
        token: String,
        sucursalId: Int?,
        fecha: LocalDate = LocalDate.now()
    ): Boolean = try {
        val fechaStr = fecha.toString()
        val data = api.asistenciaSucursal(bearer(token), fechaStr, sucursalId).data ?: return false
        val remotas = (data.empleados.orEmpty() + data.salas.orEmpty().flatMap { it.empleados })
            .flatMap { emp ->
                emp.registros.map { a ->
                    val workDate = a.fecha?.take(10)?.ifBlank { fechaStr } ?: fechaStr
                    AsistenciaLocal(
                        clientUuid = "srv-${a.id}",
                        serverId = a.id,
                        employeeId = a.empleadoId ?: emp.empleado.id,
                        status = normalizarStatusApi(a.estado.name),
                        registeredBy = a.registradoPorId,
                        registeredAt = a.fecha ?: "",
                        occurredAt = a.fecha ?: "",
                        workDate = workDate,
                        reason = a.motivo,
                        sync = true
                    )
                }
            }
            .distinctBy { it.serverId }
        guardarAsistenciasDelServidor(remotas)
        true
    } catch (e: IOException) {
        false
    } catch (e: Exception) {
        android.util.Log.e("SYNC_ROOM", "Error bajando asistencias", e)
        false
    }

    // Minúsculas xxx imprimen +00:00 en lugar de Z si el offset es UTC
    private val formatoLocal = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssxxx")
    private val formatoUtc = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'+00:00'")

    private fun ahoraLocal(zona: ZoneId = ZoneId.systemDefault()): String =
        OffsetDateTime.now(zona).format(formatoLocal)

    private fun ahoraUtc(): String =
        OffsetDateTime.now(ZoneOffset.UTC).format(formatoUtc)

    suspend fun tomarAsistencia(
        employeeId: Int,
        status: String,
        registeredBy: Int?,
        workDate: String,
        reason: String? = null,
        zona: ZoneId = ZoneId.systemDefault()
    ) {
        val esSalida = status.equals("EXITED", ignoreCase = true)
        val existente = if (esSalida) {
            asistenciaDao.obtenerSalidaPorEmpleadoYFecha(employeeId, workDate)
        } else {
            asistenciaDao.obtenerEntradaPorEmpleadoYFecha(employeeId, workDate)
        }

        val motivoLimpio = reason?.trim()?.takeIf { it.isNotEmpty() }

        // Si ya está sincronizada con exactamente el mismo estatus y motivo, no la reenviamos
        if (existente != null &&
            existente.sync &&
            existente.status.equals(status, ignoreCase = true) &&
            existente.reason?.trim().orEmpty() == motivoLimpio.orEmpty()
        ) {
            return
        }

        val occurredAt = ahoraLocal(zona)
        val registeredAt = ahoraUtc()

        if (existente != null) {
            asistenciaDao.actualizar(
                existente.copy(
                    status = status,
                    registeredBy = registeredBy ?: existente.registeredBy,
                    registeredAt = registeredAt,
                    occurredAt = occurredAt,
                    reason = motivoLimpio,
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
                    reason = motivoLimpio,
                    sync = false
                )
            )
        }
    }

    suspend fun enviarPendientes(token: String, usuarioId: Int? = null): Int =
        enviarPendientesDetallado(token, usuarioId).sincronizados

    suspend fun enviarPendientesDetallado(
        token: String,
        usuarioId: Int? = null
    ): ResultadoSync = syncMutex.withLock {
        val listaCruda = if (usuarioId != null) {
            asistenciaDao.pendientesDe(usuarioId)
        } else {
            asistenciaDao.pendientes()
        }
        val pendientes = listaCruda.sortedBy {
            kotlin.runCatching { OffsetDateTime.parse(it.occurredAt).toInstant() }.getOrNull()
        }
        if (pendientes.isEmpty()) return@withLock ResultadoSync()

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

        try {
            val response = api.sincronizarAsistencias(
                auth = bearer(token),
                body = SyncRequest(items)
            )
            val results = response.data?.results.orEmpty()
            var sincronizadas = 0
            var conflictos = 0
            var rechazadas = 0

            for (res in results) {
                val esConflict = res.error?.code.equals("CONFLICT", ignoreCase = true)
                val esRechazada = res.status.equals("rejected", ignoreCase = true)

                if (esRechazada && !esConflict) {
                    rechazadas++
                    android.util.Log.w(
                        "SYNC_ROOM",
                        "Rechazada ${res.clientUuid}: ${res.error?.code} ${res.error?.message}"
                    )
                } else {
                    if (esConflict) conflictos++
                    asistenciaDao.marcarSincronizada(
                        clientUuid = res.clientUuid,
                        serverId = res.data?.attendance?.id
                    )
                    sincronizadas++
                }
            }
            android.util.Log.d(
                "SYNC_ROOM",
                "Enviados=${items.size}, Sincronizados=$sincronizadas, Conflictos=$conflictos, Rechazadas=$rechazadas"
            )
            ResultadoSync(
                enviados = items.size,
                sincronizados = sincronizadas,
                conflictos = conflictos,
                rechazados = rechazadas,
                errorRed = false
            )
        } catch (e: IOException) {
            ResultadoSync(enviados = items.size, errorRed = true)
        } catch (e: Exception) {
            android.util.Log.e("SYNC_ROOM", "Error en POST /sync", e)
            ResultadoSync(enviados = items.size, errorRed = true)
        }
    }
}

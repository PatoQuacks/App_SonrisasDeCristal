package mx.tec.app_sonrisas.data.repository

import kotlinx.coroutines.flow.Flow
import mx.tec.app_sonrisas.data.local.AsistenciaDao
import mx.tec.app_sonrisas.data.local.AsistenciaEntity
import mx.tec.app_sonrisas.data.local.EmpleadoDao
import mx.tec.app_sonrisas.data.local.EmpleadoEntity
import mx.tec.app_sonrisas.data.local.SincronizacionDao
import mx.tec.app_sonrisas.data.local.SincronizacionEntity
import mx.tec.app_sonrisas.data.model.AsistenciaBatchRequest
import mx.tec.app_sonrisas.data.model.AsistenciaRecordRequest
import mx.tec.app_sonrisas.data.remote.ApiService
import mx.tec.app_sonrisas.data.remote.RetrofitClient
import java.io.IOException
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

class AsistenciaRepository(
    private val empleadoDao: EmpleadoDao,
    private val asistenciaDao: AsistenciaDao,
    private val syncDao: SincronizacionDao,
    private val api: ApiService = RetrofitClient.api,
) {
    val empleados: Flow<List<EmpleadoEntity>> = empleadoDao.obtenerTodos()
    val historialSync: Flow<List<SincronizacionEntity>> = syncDao.observarHistorial()
    val conteoPendientes: Flow<Int> = syncDao.contarPendientes()

    private val laboresPorDefecto = mapOf(
        1 to "Coordinación",
        2 to "Educadora",
        3 to "Asistente",
        4 to "Cocina",
        5 to "Servicios",
        6 to "Encargado",
    )

    fun asistenciaPorFecha(workDate: String): Flow<List<AsistenciaEntity>> =
        asistenciaDao.obtenerPorFecha(workDate)

    // Descarga horarios y empleados reales de FastAPI y los guarda en Room
    suspend fun refrescarCatalogo(
        token: String,
        nombresRoles: Map<Int, String>,
        horariosFallback: Map<Int, String>,
    ): Map<Int, String> {
        var mapaHorarios = horariosFallback

        try {
            val horariosApi = api.obtenerHorarios("Bearer $token").data.schedules
            if (horariosApi.isNotEmpty()) {
                mapaHorarios = horariosApi.associate { s ->
                    val primerDia = s.days.firstOrNull()
                    val etiqueta = if (primerDia != null) {
                        "${s.name} (${primerDia.entryTime.take(5)} – ${primerDia.exitTime.take(5)})"
                    } else {
                        s.name
                    }
                    s.id to etiqueta
                }
            }
        } catch (_: Exception) {
            // Conserva horarios locales si falla la consulta
        }

        try {
            val remotos = api.obtenerEmpleados("Bearer $token").data.employees
            val entidades = remotos.map { emp ->
                val rol = emp.roleName ?: nombresRoles[emp.roleId] ?: "Sin rol"
                val labor = laboresPorDefecto[emp.personnelTypeId] ?: rol
                EmpleadoEntity(
                    id = emp.id,
                    name = emp.name,
                    email = emp.email,
                    subsidiaryId = emp.subsidiaryId,
                    roomId = emp.roomId,
                    roleId = emp.roleId,
                    roleName = rol,
                    personnelTypeId = emp.personnelTypeId,
                    labor = labor,
                    scheduleId = emp.scheduleId,
                    horario = mapaHorarios[emp.scheduleId] ?: "Sin horario",
                )
            }
            if (entidades.isNotEmpty()) {
                empleadoDao.insertarTodos(entidades)
            }
        } catch (_: Exception) {
            // Sin internet o error de API: Room conserva los empleados previos
        }

        return mapaHorarios
    }

    suspend fun precargarSiVacio(empleadosLocales: List<EmpleadoEntity>) {
        if (empleadoDao.contar() == 0) {
            empleadoDao.insertarTodos(empleadosLocales)
        }
    }

    suspend fun insertarEmpleado(empleado: EmpleadoEntity) {
        empleadoDao.insertar(empleado)
    }

    suspend fun eliminarEmpleado(id: Int) {
        empleadoDao.eliminarPorId(id)
    }

    // Tomar asistencia: siempre guarda en Room y en la tabla de sincronizacion
    suspend fun guardarAsistenciaLocal(
        empleado: EmpleadoEntity,
        workDate: String,
        status: String,
        reason: String,
        exitOccurredAt: String? = null,
    ) {
        val ahoraIso = OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
        val existente = asistenciaDao.buscarPorEmpleadoYFecha(empleado.id, workDate)

        val asistenciaId: Int
        val clientUuidFinal: String
        val occurredAtFinal: String
        val exitFinal: String?

        if (existente == null) {
            clientUuidFinal = UUID.randomUUID().toString()
            occurredAtFinal = ahoraIso
            exitFinal = exitOccurredAt
            asistenciaId = asistenciaDao.insertar(
                AsistenciaEntity(
                    employeeId = empleado.id,
                    workDate = workDate,
                    status = status,
                    occurredAt = occurredAtFinal,
                    exitOccurredAt = exitFinal,
                    roomId = empleado.roomId,
                    scheduleId = empleado.scheduleId,
                    reason = reason,
                    clientUuid = clientUuidFinal,
                    sincronizada = false,
                ),
            ).toInt()
        } else {
            asistenciaId = existente.id
            clientUuidFinal = existente.clientUuid
            occurredAtFinal = existente.occurredAt
            exitFinal = exitOccurredAt ?: existente.exitOccurredAt
            asistenciaDao.actualizar(
                existente.copy(
                    status = status,
                    reason = reason,
                    exitOccurredAt = exitFinal,
                    sincronizada = false,
                ),
            )
        }

        val syncExistente = syncDao.buscarPorAsistencia(asistenciaId)
        val registroSync = SincronizacionEntity(
            id = syncExistente?.id ?: 0,
            asistenciaId = asistenciaId,
            clientUuid = clientUuidFinal,
            employeeId = empleado.id,
            nombreEmpleado = empleado.name,
            rolEtiqueta = empleado.roleName,
            labor = empleado.labor,
            horario = empleado.horario,
            roomId = empleado.roomId,
            scheduleId = empleado.scheduleId,
            workDate = workDate,
            status = status,
            reason = reason,
            occurredAt = occurredAtFinal,
            exitOccurredAt = exitFinal,
            sincronizado = false,
            fechaSync = null,
        )

        if (syncExistente == null) syncDao.insertar(registroSync)
        else syncDao.actualizar(registroSync)
    }

    suspend fun guardarSalidaLocal(employeeId: Int, workDate: String, exitIso: String) {
        val existente = asistenciaDao.buscarPorEmpleadoYFecha(employeeId, workDate) ?: return
        asistenciaDao.actualizar(existente.copy(exitOccurredAt = exitIso, sincronizada = false))
        val syncItem = syncDao.buscarPorAsistencia(existente.id)
        if (syncItem != null) {
            syncDao.actualizar(syncItem.copy(exitOccurredAt = exitIso, sincronizado = false))
        }
    }

    // Cuando regresa el internet: recorre pendientes con ciclo for y regresa lo sincronizado
    suspend fun enviarPendientes(token: String): List<SincronizacionEntity> {
        val sincronizadosAhora = mutableListOf<SincronizacionEntity>()
        val pendientes = asistenciaDao.pendientes()
        val marcaSync = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))

        try {
            for (asistencia in pendientes) {
                val payload = AsistenciaBatchRequest(
                    records = listOf(
                        AsistenciaRecordRequest(
                            employeeId = asistencia.employeeId,
                            status = aEstadoApi(asistencia.status),
                            reason = asistencia.reason.ifBlank { null },
                            occurredAt = asistencia.occurredAt,
                            clientUuid = asistencia.clientUuid,
                        ),
                    ),
                )

                val respuesta = api.registrarAsistencia("Bearer $token", payload)

                if (respuesta.isSuccessful) {
                    asistenciaDao.actualizar(asistencia.copy(sincronizada = true))
                    val syncItem = syncDao.buscarPorAsistencia(asistencia.id)
                    if (syncItem != null) {
                        val actualizado = syncItem.copy(
                            sincronizado = true,
                            fechaSync = marcaSync,
                        )
                        syncDao.actualizar(actualizado)
                        sincronizadosAhora.add(actualizado)
                    }
                }
            }
        } catch (_: IOException) {
            // Si se pierde la red a la mitad, los faltantes siguen pendientes
        }

        return sincronizadosAhora
    }

    //ahorita vemos que pedo.
    private fun aEstadoApi(estadoLocal: String): String = when (estadoLocal) {
        "Presente" -> "ON_TIME"
        "Tardanza" -> "LATE"
        "Ausente" -> "ABSENT"
        else -> "ON_TIME"
    }
}
package mx.tec.app_sonrisas.data.repository

import mx.tec.app_sonrisas.data.model.AsistenciaPorEmpleado
import mx.tec.app_sonrisas.data.model.HorarioSucursal
import mx.tec.app_sonrisas.data.model.RegistrarAsistenciaSucursalRequest
import mx.tec.app_sonrisas.data.model.RegistrarSalidasSucursalRequest
import mx.tec.app_sonrisas.data.remote.ApiService
import mx.tec.app_sonrisas.data.remote.RetrofitClient
import mx.tec.app_sonrisas.navigation.NivelUsuario
import java.time.LocalDate

class AsistenciaSucursalRepository(
    private val api: ApiService = RetrofitClient.api,
) {
    suspend fun obtenerAsistencia(
        token: String,
        sucursalId: Int?,
        fecha: LocalDate,
    ): List<AsistenciaPorEmpleado> =
        obtenerAsistenciaTodosLosRoles(token, sucursalId, fecha)
            .filter { it.empleado.roleId == NivelUsuario.EMPLEADO }

    // Igual que obtenerAsistencia, pero sin quitar a coordinadores ni responsables: con ellos
    // se sabe el nombre de quien registró cada asistencia (registered_by).
    suspend fun obtenerAsistenciaTodosLosRoles(
        token: String,
        sucursalId: Int?,
        fecha: LocalDate,
    ): List<AsistenciaPorEmpleado> {
        val respuesta = api.asistenciaSucursal("Bearer $token", fecha.toString(), sucursalId)
        check(respuesta.success)
        val datos = respuesta.data
        return datos.empleados ?: checkNotNull(datos.salas).flatMap { it.empleados }
    }

    suspend fun obtenerHorarios(token: String): List<HorarioSucursal> {
        val respuesta = api.listarHorarios("Bearer $token")
        check(respuesta.success)
        return respuesta.data.horarios
    }

    suspend fun registrarAsistencia(token: String, datos: RegistrarAsistenciaSucursalRequest) =
        api.registrarAsistenciaSucursal("Bearer $token", datos).let { respuesta ->
            check(respuesta.success)
            respuesta.data.registros
        }

    suspend fun registrarSalidas(token: String, datos: RegistrarSalidasSucursalRequest) =
        api.registrarSalidasSucursal("Bearer $token", datos).let { respuesta ->
            check(respuesta.success)
            respuesta.data.registros
        }
}

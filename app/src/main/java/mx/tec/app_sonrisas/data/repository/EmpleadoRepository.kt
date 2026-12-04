package mx.tec.app_sonrisas.data.repository

import mx.tec.app_sonrisas.data.model.BajaEmpleadoRequest
import mx.tec.app_sonrisas.data.model.CrearEmpleadoRequest
import mx.tec.app_sonrisas.data.model.CrearSalaRequest
import mx.tec.app_sonrisas.data.model.Employee
import mx.tec.app_sonrisas.data.model.Sala
import mx.tec.app_sonrisas.data.model.TipoPersonal
import mx.tec.app_sonrisas.data.remote.ApiService
import mx.tec.app_sonrisas.data.remote.RetrofitClient
import mx.tec.app_sonrisas.navigation.NivelUsuario

class EmpleadoRepository(
    private val api: ApiService = RetrofitClient.api,
) {
    suspend fun getEmpleados(token: String, sucursalId: Int? = null): List<Employee> {
        return api.enlistarEmpleados("Bearer $token", sucursalId = sucursalId).data.employees
    }

    // Nombre de un empleado por su id (GET /employee/{id}).
    suspend fun getNombreEmpleado(token: String, empleadoId: Int): String =
        api.obtenerEmpleado("Bearer $token", empleadoId).data.empleado.name

    // Alta en la base (POST /employee). Si la API la rechaza, lanza HttpException.
    suspend fun crearEmpleado(token: String, datos: CrearEmpleadoRequest) {
        val respuesta = api.crearEmpleado("Bearer $token", datos)
        check(respuesta.success)
    }

    // Baja en la base (POST /employee/{id}/termination). Si la API la rechaza, lanza HttpException.
    suspend fun darDeBaja(token: String, empleadoId: Int, motivo: String) {
        val respuesta = api.darDeBajaEmpleado("Bearer $token", empleadoId, BajaEmpleadoRequest(motivo))
        check(respuesta.success)
    }

    // Tipos de personal de la base (GET /personnel-type). El 0 ("Unspecified") se quita
    // porque la API no deja asignarlo.
    suspend fun getTiposPersonal(token: String): List<TipoPersonal> =
        api.listarTiposPersonal("Bearer $token").data.tipos.filter { it.id > 0 }

    // role_id: los 4 roles principales. Son los mismos números de NivelUsuario
    // (PermisosUsuario.kt), que decide qué pantallas ve cada quien.
    fun getNombresRoles(): Map<Int, String> {
        return mapOf(
            NivelUsuario.DIRECTOR to "Director",
            NivelUsuario.RESPONSABLE to "Responsable",
            NivelUsuario.COORDINADOR to "Coordinador",
            NivelUsuario.EMPLEADO to "Empleado",
        )
    }

    suspend fun listarSalas(token: String): List<Sala> =
        api.listarSalas("Bearer $token").data.salas

    suspend fun crearSala(token: String, nombre: String, personalMinimo: Int): Sala =
        api.crearSala("Bearer $token", CrearSalaRequest(nombre, personalMinimo)).data.sala
}

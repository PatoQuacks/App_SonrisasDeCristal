package mx.tec.app_sonrisas.data.repository

import mx.tec.app_sonrisas.data.model.CapacitacionEmpleado
import mx.tec.app_sonrisas.data.model.CrearCapacitacionRequest
import mx.tec.app_sonrisas.data.remote.ApiService
import mx.tec.app_sonrisas.data.remote.RetrofitClient

class CapacitacionesRepository(
    private val api: ApiService = RetrofitClient.api,
) {
    suspend fun obtener(token: String, sucursalId: Int): List<CapacitacionEmpleado> {
        val respuesta = api.catalogoCapacitaciones("Bearer $token", sucursalId)
        check(respuesta.success)
        return respuesta.data.capacitaciones.filter { it.sucursalId == sucursalId }
    }

    suspend fun crear(token: String, datos: CrearCapacitacionRequest): CapacitacionEmpleado {
        val respuesta = api.crearCapacitacion("Bearer $token", datos)
        check(respuesta.success)
        return respuesta.data.capacitacion
    }
}

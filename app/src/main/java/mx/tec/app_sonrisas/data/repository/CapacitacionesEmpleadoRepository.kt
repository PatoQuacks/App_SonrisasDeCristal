package mx.tec.app_sonrisas.data.repository

import mx.tec.app_sonrisas.data.model.CapacitacionEmpleado
import mx.tec.app_sonrisas.data.remote.ApiService
import mx.tec.app_sonrisas.data.remote.RetrofitClient

class CapacitacionesEmpleadoRepository(
    private val api: ApiService = RetrofitClient.api,
) {
    suspend fun obtenerCapacitaciones(token: String): List<CapacitacionEmpleado> =
        api.catalogoCapacitaciones("Bearer $token").data.capacitaciones
}

package mx.tec.app_sonrisas.data.repository

import mx.tec.app_sonrisas.data.model.CrearIncidenciaRequest
import mx.tec.app_sonrisas.data.model.IncidenciasResponse
import mx.tec.app_sonrisas.data.model.TipoIncidencia
import mx.tec.app_sonrisas.data.remote.ApiService
import mx.tec.app_sonrisas.data.remote.RetrofitClient

class IncidenciasRepository(
    private val api: ApiService = RetrofitClient.api,
) {
    suspend fun obtener(token: String): IncidenciasResponse {
        val respuesta = api.listarIncidencias("Bearer $token")
        check(respuesta.success)
        return respuesta.data
    }

    suspend fun obtenerTipos(token: String): List<TipoIncidencia> {
        val respuesta = api.listarTiposIncidencia("Bearer $token")
        check(respuesta.success)
        return respuesta.data.tipos
    }

    suspend fun crear(token: String, datos: CrearIncidenciaRequest): Int {
        val respuesta = api.crearIncidencia("Bearer $token", datos)
        check(respuesta.success)
        return respuesta.data.incidencia.id
    }
}

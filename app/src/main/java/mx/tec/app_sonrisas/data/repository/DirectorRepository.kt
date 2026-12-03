package mx.tec.app_sonrisas.data.repository

import mx.tec.app_sonrisas.data.model.AsistenciaReporteDto
import mx.tec.app_sonrisas.data.model.CoberturaDto
import mx.tec.app_sonrisas.data.model.RotacionDto
import mx.tec.app_sonrisas.data.remote.ApiService

class DirectorRepository(private val api: ApiService) {

    private fun bearer(token: String) = "Bearer $token"

    suspend fun obtenerSucursales(token: String): Result<List<mx.tec.app_sonrisas.data.model.SubsidiaryDto>> = runCatching {
        val response = api.obtenerSucursales(bearer(token))
        response.data?.subsidiaries.orEmpty()
    }

    suspend fun obtenerCobertura(token: String): Result<List<CoberturaDto>> = runCatching {
        val response = api.obtenerCobertura(bearer(token))
        response.data?.sites.orEmpty()
    }

    suspend fun obtenerReporteRotacion(
        token: String,
        from: String,
        to: String
    ): Result<List<RotacionDto>> = runCatching {
        val response = api.obtenerReporteRotacion(bearer(token), from, to, "json")
        response.data?.rows.orEmpty()
    }

    suspend fun obtenerReporteAsistencia(
        token: String,
        from: String,
        to: String
    ): Result<List<AsistenciaReporteDto>> = runCatching {
        val response = api.obtenerReporteAsistencia(bearer(token), from, to, "json")
        response.data?.rows.orEmpty()
    }
}

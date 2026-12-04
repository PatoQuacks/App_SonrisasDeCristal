package mx.tec.app_sonrisas.data.repository

import mx.tec.app_sonrisas.data.model.ActualizarPermisosCoordinadorRequest
import mx.tec.app_sonrisas.data.model.CoordinadorApi
import mx.tec.app_sonrisas.data.model.IncidenciaApi
import mx.tec.app_sonrisas.data.remote.ApiService
import mx.tec.app_sonrisas.data.remote.RetrofitClient
import mx.tec.app_sonrisas.navigation.NivelUsuario

class CoordinadoresRepository(private val api: ApiService = RetrofitClient.api) {
    suspend fun obtener(token: String, sucursalId: Int): List<CoordinadorApi> =
        obtenerPaginas { offset ->
            val respuesta = api.listarCoordinadores("Bearer $token", sucursalId, offset)
            check(respuesta.success)
            respuesta.data.coordinadores to respuesta.data.total
        }

    suspend fun obtenerIncidentes(token: String, coordinadorId: Int): List<IncidenciaApi> =
        obtenerPaginas { offset ->
            val respuesta = api.listarIncidentesCoordinador("Bearer $token", coordinadorId, offset)
            check(respuesta.success)
            respuesta.data.incidencias to respuesta.data.total
        }

    suspend fun obtenerPermisos(token: String, sucursalId: Int): Map<Int, Map<String, Boolean>?> =
        obtenerPaginas { offset ->
            val respuesta = api.enlistarEmpleados(
                "Bearer $token",
                roleId = NivelUsuario.COORDINADOR,
                sucursalId = sucursalId,
                conPermisos = true,
                offset = offset,
            )
            check(respuesta.success)
            respuesta.data.employees to (respuesta.data.total ?: offset + respuesta.data.employees.size)
        }.filter { it.roleId == NivelUsuario.COORDINADOR && it.subsidiaryId == sucursalId }
            .associate { it.id to it.permissions }

    suspend fun actualizarPermisos(
        token: String,
        coordinadorId: Int,
        denegados: List<String>,
    ): Map<String, Boolean> {
        val respuesta = api.actualizarPermisosCoordinador(
            "Bearer $token", coordinadorId, ActualizarPermisosCoordinadorRequest(denegados),
        )
        check(respuesta.success)
        return respuesta.data.permissions
    }

    private suspend fun <T> obtenerPaginas(
        obtenerPagina: suspend (Int) -> Pair<List<T>, Int>,
    ): List<T> {
        val elementos = mutableListOf<T>()
        do {
            val (pagina, total) = obtenerPagina(elementos.size)
            elementos.addAll(pagina)
        } while (pagina.isNotEmpty() && elementos.size < total)
        return elementos
    }
}

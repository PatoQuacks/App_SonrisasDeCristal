package mx.tec.app_sonrisas.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CoordinadoresResponse(
    @SerialName("coordinators") val coordinadores: List<CoordinadorApi>,
    val total: Int,
)

@Serializable
data class CoordinadorApi(
    val id: Int,
    @SerialName("name") val nombre: String,
    @SerialName("room_id") val salaId: Int? = null,
    @SerialName("schedule_id") val turnoId: Int? = null,
    @SerialName("incident_count") val totalIncidentes: Int,
)

@Serializable
data class ActualizarPermisosCoordinadorRequest(
    @SerialName("denied_permissions") val permisosDenegados: List<String>,
)

@Serializable
data class PermisosCoordinadorResponse(val permissions: Map<String, Boolean>)

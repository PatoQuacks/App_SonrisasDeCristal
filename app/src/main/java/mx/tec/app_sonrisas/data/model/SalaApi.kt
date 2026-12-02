package mx.tec.app_sonrisas.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SalasResponse(@SerialName("rooms") val salas: List<Sala>)

@Serializable
data class CrearSalaRequest(
    @SerialName("name") val nombre: String,
    @SerialName("required_personal") val personalMinimo: Int,
)

@Serializable
data class CrearSalaResponse(@SerialName("room") val sala: Sala)

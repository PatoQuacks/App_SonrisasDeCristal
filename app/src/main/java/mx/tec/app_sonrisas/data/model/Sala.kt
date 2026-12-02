package mx.tec.app_sonrisas.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Sala(
    val id: Int,
    @SerialName("name") val nombre: String,
    @SerialName("required_personal") val personalMinimo: Int,
    @SerialName("subsidiary_id") val sucursalId: Int,
    @SerialName("assigned_count") val personalAsignado: Int? = null,
) {
    val faltantes: Int?
        get() = personalAsignado?.let { (personalMinimo - it).coerceAtLeast(0) }
}

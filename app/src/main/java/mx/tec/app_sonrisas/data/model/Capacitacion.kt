package mx.tec.app_sonrisas.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CrearCapacitacionRequest(
    @SerialName("name") val nombre: String,
    @SerialName("description") val descripcion: String,
    @SerialName("starts_at") val inicio: String?,
    @SerialName("due_at") val vencimiento: String,
    @SerialName("subsidiary_id") val sucursalId: Int,
) {
    companion object {
        const val MAX_NOMBRE = 100
        const val MAX_DESCRIPCION = 255
    }
}

@Serializable
data class CrearCapacitacionResponse(
    @SerialName("capacitation") val capacitacion: CapacitacionEmpleado,
)

package mx.tec.app_sonrisas.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import java.time.LocalDate

@Serializable
data class CapacitacionesEmpleadoResponse(
    @SerialName("capacitations") val capacitaciones: List<CapacitacionEmpleado>,
)

@Serializable
data class CapacitacionEmpleado(
    val id: Int,
    @SerialName("name") val nombre: String,
    @SerialName("description") val descripcion: String,
    @SerialName("starts_at") val inicio: String? = null,
    @SerialName("due_at") val vencimiento: String? = null,
    @SerialName("subsidiary_id") val sucursalId: Int? = null,
) {
    @Transient
    val fechaInicio: LocalDate? = inicio?.let(LocalDate::parse)

    @Transient
    val fechaLimite: LocalDate? = vencimiento?.let(LocalDate::parse)
}

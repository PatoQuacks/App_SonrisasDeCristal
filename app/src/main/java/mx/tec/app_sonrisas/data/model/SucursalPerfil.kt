package mx.tec.app_sonrisas.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.DateTimeException
import java.time.ZoneId

@Serializable
data class SucursalPerfil(
    val id: Int,
    @SerialName("name") val nombre: String? = null,
    @SerialName("timezone") val zonaHoraria: String? = null,
    @SerialName("latitude") val latitud: Double? = null,
    @SerialName("longitude") val longitud: Double? = null,
) {
    val zonaId: ZoneId?
        get() = try {
            zonaHoraria?.let(ZoneId::of)
        } catch (_: DateTimeException) {
            null
        }
}

package mx.tec.app_sonrisas.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Cuerpo de POST /employee (alta de personal). Solo el Responsable (write.employee.local)
// puede crear empleados. La sucursal la pone el servidor (la del Responsable) y la fecha
// de alta es hoy. room_id y schedule_id son opcionales para la API.
@Serializable
data class CrearEmpleadoRequest(
    @SerialName("name") val nombre: String,
    // Debe contener "@" y no estar registrado (si ya existe, la API responde 409).
    @SerialName("email") val correo: String,
    // Viaja solo en esta petición; el servidor la guarda cifrada (bcrypt).
    @SerialName("password") val contrasena: String,
    @SerialName("role_id") val rolId: Int,
    @SerialName("personnel_type_id") val tipoPersonalId: Int,
    @SerialName("room_id") val salaId: Int? = null,
    @SerialName("schedule_id") val turnoId: Int? = null,
)

// Cuerpo de POST /employee/{id}/termination. El motivo es obligatorio (máximo 255
// caracteres). La fecha de baja la pone el servidor (hoy).
@Serializable
data class BajaEmpleadoRequest(
    @SerialName("reason") val motivo: String,
) {
    companion object {
        const val MAX_MOTIVO = 255
    }
}

// Respuesta de GET /personnel-type: el catálogo de tipos de personal de la base.
@Serializable
data class TiposPersonalResponse(
    @SerialName("personnel_types") val tipos: List<TipoPersonal> = emptyList(),
)

@Serializable
data class TipoPersonal(
    val id: Int,
    @SerialName("name") val nombre: String,
)

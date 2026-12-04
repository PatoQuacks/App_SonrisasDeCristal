package mx.tec.app_sonrisas.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Datos del perfil devueltos por la API (dentro de "profile" en login o como "data" en GET /session).
 */
@Serializable
data class PerfilData(
    @SerialName("employee_id") val employeeId: Int,
    val name: String,
    val email: String,
    @SerialName("role_id") val roleId: Int,
    @SerialName("role_name") val roleName: String,
    @SerialName("role_alias") val roleAlias: String? = null,
    @SerialName("subsidiary_id") val subsidiaryId: Int? = null,
    val subsidiary: SucursalPerfil? = null,
    @SerialName("subsidiary_name") val subsidiaryName: String? = null,
    @SerialName("room_id") val roomId: Int? = null,
    val permissions: List<String> = emptyList(),
    @SerialName("privacy_notice_accepted") val privacyNoticeAccepted: Boolean = false,
)

// =========================================================================
// Funciones de mapeo entre los DTOs de la API y los modelos de la app
// =========================================================================

fun PerfilData.toUsuario(): Usuario = Usuario(
    id = employeeId,
    nombre = name,
    correo = email,
    roleId = roleId,
    rol = roleName,
    sucursal = subsidiary ?: subsidiaryId?.takeIf { it > 0 }?.let { id ->
        SucursalPerfil(id = id, nombre = subsidiaryName)
    },
    salaId = roomId,
    //permissions = permissions,
)

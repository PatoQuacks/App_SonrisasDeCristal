package mx.tec.app_sonrisas.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// =========================================================================
// DTOs para deserializar las respuestas reales de la API (JSON)
// =========================================================================

/**
 * Envoltorio estándar que regresa la API para todas sus respuestas.
 */
@Serializable
data class ApiResponse<T>(
    val success: Boolean,
    val message: String? = null,
    val data: T,
)

/**
 * Objeto "data" retornado por el endpoint POST /session (login).
 */
@Serializable
data class LoginDataResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("token_type") val tokenType: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null,
    val profile: PerfilData? = null,
)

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
    @SerialName("subsidiary_name") val subsidiaryName: String? = null,
    @SerialName("room_id") val roomId: Int? = null,
    val permissions: List<String> = emptyList(),
    @SerialName("privacy_notice_accepted") val privacyNoticeAccepted: Boolean = false,
)

// =========================================================================
// Modelos que utiliza la aplicación
// =========================================================================

// Lo que mandamos a POST /session
@Serializable
data class LoginRequest(
    @SerialName("email") val correo: String,
    val password: String,
)

// Lo que la app espera de Login (mantiene la propiedad `token`)
@Serializable
data class LoginResponse(
    val token: String,
)

// Lo que la app utiliza para la sesión y permisos (mantiene `id`, `correo` y `rol`)
@Serializable
data class Usuario(
    val id: Int,
    val nombre: String? = null,
    val correo: String,
    val roleId: Int,
    val rol: String,
    //revisar más adelante implemenatcion de permisos
    //val permissions: List<String> = emptyList(),
)

// =========================================================================
// Funciones de mapeo entre los DTOs de la API y los modelos de la app
// =========================================================================

fun LoginDataResponse.toLoginResponse(): LoginResponse = LoginResponse(
    token = accessToken,
)

fun PerfilData.toUsuario(): Usuario = Usuario(
    id = employeeId,
    nombre = name,
    correo = email,
    roleId = roleId,
    rol = roleName,
    //permissions = permissions,
)

package mx.tec.app_sonrisas.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import mx.tec.app_sonrisas.data.model.PerfilData

// =========================================================================
// DTOs para deserializar las respuestas reales de la API (JSON)
// =========================================================================

/**
 * Envoltorio estándar que regresa la API para la mayoria de sus respuestas.
 */
@Serializable
data class ApiResponse<T>(
    val success: Boolean,
    val message: String? = null,
    val data: T,
)

/**
 * Envoltorio estándar que regresa la API para respuestas sin datos.
 */
@Serializable
data class NoDataApiResponse(
    val success: Boolean,
    val message: String? = null,
)


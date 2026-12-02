package mx.tec.app_sonrisas.data.model
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import mx.tec.app_sonrisas.data.model.PerfilData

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
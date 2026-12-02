package mx.tec.app_sonrisas.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Lo que mandamos a POST /session
@Serializable
data class LoginRequest(
    @SerialName("email") val correo: String,
    val password: String,
)
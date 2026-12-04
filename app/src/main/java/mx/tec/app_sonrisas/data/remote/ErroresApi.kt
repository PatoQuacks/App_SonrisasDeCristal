package mx.tec.app_sonrisas.data.remote

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException

// Texto "message" que manda la API cuando rechaza una petición:
//   { "success": false, "message": "…", "error": { "code": "…" } }
// Sirve para mostrar el motivo exacto (por ejemplo, qué campo está mal).
// Regresa null si el cuerpo no trae mensaje. Retrofit ya guardó ese cuerpo en memoria,
// así que leerlo no hace otra petición.
fun HttpException.mensajeApi(): String? = try {
    val cuerpo = response()?.errorBody()?.string()
    if (cuerpo.isNullOrBlank()) {
        null
    } else {
        Json.parseToJsonElement(cuerpo).jsonObject["message"]
            ?.jsonPrimitive
            ?.contentOrNull
            ?.takeIf { it.isNotBlank() }
    }
} catch (_: Exception) {
    null
}

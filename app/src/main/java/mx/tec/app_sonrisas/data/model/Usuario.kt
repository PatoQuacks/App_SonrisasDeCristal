package mx.tec.app_sonrisas.data.model

import kotlinx.serialization.Serializable

// Lo que la app utiliza para la sesión y permisos (mantiene `id`, `correo` y `rol`)
@Serializable
data class Usuario(
    val id: Int,
    val nombre: String? = null,
    val correo: String,
    val roleId: Int,
    val rol: String,
    val sucursal: SucursalPerfil? = null,
    // Sala de quien inició sesión (room_id del perfil). Un coordinador solo puede ver y
    // tomar la asistencia de su sala.
    val salaId: Int? = null,
    //revisar más adelante implemenatcion de permisos
    //val permissions: List<String> = emptyList(),
)

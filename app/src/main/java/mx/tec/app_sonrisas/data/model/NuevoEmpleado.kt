package mx.tec.app_sonrisas.data.model

// Lo que captura el formulario "Agregar empleado".
// La contraseña no viaja aquí a propósito: la app no la guarda.
data class NuevoEmpleado(
    val nombre: String,
    val correo: String,
    // Tipo de personal elegido (va a Employee.occupation).
    val ocupacion: String,
    val roomId: Int,
    val scheduleId: Int,
)

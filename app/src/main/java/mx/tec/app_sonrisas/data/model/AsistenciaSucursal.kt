package mx.tec.app_sonrisas.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeParseException

@Serializable
data class AsistenciaSucursalResponse(
    @SerialName("employees") val empleados: List<AsistenciaPorEmpleado>? = null,
    @SerialName("rooms") val salas: List<AsistenciaPorSala>? = null,
)

@Serializable
data class AsistenciaPorSala(@SerialName("employees") val empleados: List<AsistenciaPorEmpleado>)

@Serializable
data class AsistenciaPorEmpleado(
    @SerialName("employee") val empleado: Employee,
    @SerialName("attendances") val registros: List<RegistroAsistenciaPersonal>,
)

@Serializable
data class RegistrarAsistenciaSucursalRequest(
    @SerialName("records") val registros: List<MarcaAsistenciaSucursal>,
)

@Serializable
data class MarcaAsistenciaSucursal(
    @SerialName("employee_id") val empleadoId: Int,
    @SerialName("status") val estado: EstadoAsistenciaPersonal,
    @SerialName("reason") val motivo: String? = null,
    @SerialName("client_uuid") val uuid: String,
)

@Serializable
data class RegistrarSalidasSucursalRequest(
    @SerialName("employee_ids") val empleadosIds: List<Int>,
    @SerialName("client_uuids") val uuids: List<String>,
)

@Serializable
data class RegistroAsistenciaSucursalResponse(
    @SerialName("attendances") val registros: List<RegistroAsistenciaPersonal>,
)

@Serializable
data class HorariosSucursalResponse(@SerialName("schedules") val horarios: List<HorarioSucursal>)

@Serializable
data class HorarioSucursal(
    val id: Int,
    @SerialName("name") val nombre: String,
    @SerialName("days") val dias: List<DiaTurnoPersonal>,
) {
    fun estaActivo(ahora: LocalDateTime): Boolean {
        val hoy = ahora.dayOfWeek
        val ayer = hoy.minus(1)
        val hora = ahora.toLocalTime()
        return dias.any { dia ->
            val diaSemana = dia.dia.diaSemana
            if (diaSemana != hoy && diaSemana != ayer) return@any false
            try {
                val entrada = LocalTime.parse(dia.entrada)
                val salida = LocalTime.parse(dia.salida)
                when {
                    entrada > salida && diaSemana == ayer -> hora < salida
                    entrada > salida -> hora >= entrada
                    diaSemana == hoy -> hora >= entrada && hora < salida
                    else -> false
                }
            } catch (_: DateTimeParseException) {
                false
            }
        }
    }

    // Texto para mostrar el turno, por ejemplo "Matutino (07:00 – 15:00)": el nombre que
    // tiene en la base y el horario de ese día (o del primero que tenga, si ese día no trabaja).
    fun etiqueta(dia: DayOfWeek): String {
        val horario = dias.firstOrNull { it.dia.diaSemana == dia } ?: dias.firstOrNull() ?: return nombre
        return "$nombre (${horario.entrada.take(5)} – ${horario.salida.take(5)})"
    }
}

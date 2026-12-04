package mx.tec.app_sonrisas.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.DayOfWeek

@Serializable
data class TurnoPersonalResponse(@SerialName("schedule") val turno: TurnoPersonal?)

@Serializable
data class TurnoPersonal(@SerialName("days") val dias: List<DiaTurnoPersonal>)

@Serializable
data class DiaTurnoPersonal(
    @SerialName("day") val dia: DiaSemanaApi,
    @SerialName("entry_time") val entrada: String,
    @SerialName("exit_time") val salida: String,
)

@Serializable
enum class DiaSemanaApi(val diaSemana: DayOfWeek) {
    @SerialName("Mo") LUNES(DayOfWeek.MONDAY),
    @SerialName("Tu") MARTES(DayOfWeek.TUESDAY),
    @SerialName("We") MIERCOLES(DayOfWeek.WEDNESDAY),
    @SerialName("Th") JUEVES(DayOfWeek.THURSDAY),
    @SerialName("Fr") VIERNES(DayOfWeek.FRIDAY),
    @SerialName("Sa") SABADO(DayOfWeek.SATURDAY),
    @SerialName("Su") DOMINGO(DayOfWeek.SUNDAY),
}

@Serializable
data class AsistenciaPersonalResponse(
    @SerialName("attendances") val registros: List<RegistroAsistenciaPersonal>,
)

@Serializable
data class RegistroPersonalResponse(
    @SerialName("attendance") val registro: RegistroAsistenciaPersonal,
)

@Serializable
data class RegistroAsistenciaPersonal(
    val id: Int,
    @SerialName("status") val estado: EstadoAsistenciaPersonal,
    @SerialName("occurred_at") val hora: String,
    @SerialName("work_date") val fecha: String,
    @SerialName("reason") val motivo: String? = null,
    @SerialName("employee_id") val empleadoId: Int? = null,
    // Id del empleado que guardó este registro (un coordinador, el responsable o el mismo
    // empleado). Lo pone el servidor con la cuenta que hizo el POST.
    @SerialName("registered_by") val registradoPorId: Int? = null,
)

// Respuesta de GET /employee/{id}.
@Serializable
data class EmpleadoDetalleResponse(
    @SerialName("employee") val empleado: Employee,
)

@Serializable
enum class EstadoAsistenciaPersonal {
    ON_TIME,
    LATE,
    EXITED,
    ABSENT,
}

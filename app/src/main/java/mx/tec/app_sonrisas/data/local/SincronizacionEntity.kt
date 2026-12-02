package mx.tec.app_sonrisas.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sincronizaciones",
    foreignKeys = [
        ForeignKey(
            entity = AsistenciaEntity::class,
            parentColumns = ["id"],
            childColumns = ["asistencia_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["asistencia_id"])],
)

data class SincronizacionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    @ColumnInfo(name = "asistencia_id") val asistenciaId: Int,
    @ColumnInfo(name = "client_uuid") val clientUuid: String,
    @ColumnInfo(name = "employee_id") val employeeId: Int,
    @ColumnInfo(name = "nombre_empleado") val nombreEmpleado: String,
    @ColumnInfo(name = "rol_etiqueta") val rolEtiqueta: String,
    val labor: String,
    val horario: String,
    @ColumnInfo(name = "room_id") val roomId: Int?,
    @ColumnInfo(name = "schedule_id") val scheduleId: Int?,
    @ColumnInfo(name = "work_date") val workDate: String,
    val status: String,
    val reason: String,
    @ColumnInfo(name = "occurred_at") val occurredAt: String,
    @ColumnInfo(name = "exit_occurred_at") val exitOccurredAt: String? = null,
    val sincronizado: Boolean = false,
    @ColumnInfo(name = "fecha_sync") val fechaSync: String? = null,


)
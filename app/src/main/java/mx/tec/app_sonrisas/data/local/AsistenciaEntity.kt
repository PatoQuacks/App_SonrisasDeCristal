package mx.tec.app_sonrisas.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "asistencias",
    foreignKeys = [
        ForeignKey(
            entity = EmpleadoEntity::class,
            parentColumns = ["id"],
            childColumns = ["employee_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["employee_id"]),
        Index(value = ["client_uuid"], unique = true),
    ],
)

data class AsistenciaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    @ColumnInfo(name = "employee_id") val employeeId: Int,
    @ColumnInfo(name = "work_date") val workDate: String,
    val status: String,
    @ColumnInfo(name = "occurred_at") val occurredAt: String,
    @ColumnInfo(name = "exit_occurred_at") val exitOccurredAt: String? = null,
    @ColumnInfo(name ="room_id") val roomId: Int? = null,
    @ColumnInfo(name = "schedule_id") val scheduleId: Int? = null,
    val reason: String = "",
    @ColumnInfo(name = "client_uuid") val clientUuid: String = UUID.randomUUID().toString(),
    val sincronizada: Boolean = false,
)
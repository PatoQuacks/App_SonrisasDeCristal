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
            entity = EmpleadoLocal::class,
            parentColumns = ["id"],
            childColumns = ["employee_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("employee_id")]
)
data class AsistenciaLocal(
    @PrimaryKey
    @ColumnInfo(name = "client_uuid")
    val clientUuid: String = UUID.randomUUID().toString(),

    @ColumnInfo(name = "server_id")
    val serverId: Int? = null,

    @ColumnInfo(name = "employee_id")
    val employeeId: Int,

    @ColumnInfo(name = "status")
    val status: String,

    @ColumnInfo(name = "registered_by")
    val registeredBy: Int? = null,

    @ColumnInfo(name = "registered_at")
    val registeredAt: String? = null,

    @ColumnInfo(name = "occurred_at")
    val occurredAt: String,

    @ColumnInfo(name = "work_date")
    val workDate: String,

    @ColumnInfo(name = "reason")
    val reason: String? = null,

    @ColumnInfo(name = "sync")
    val sync: Boolean = false
)

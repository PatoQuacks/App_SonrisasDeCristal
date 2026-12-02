package mx.tec.app_sonrisas.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "empleados")
data class EmpleadoEntity(
    @PrimaryKey
    val id: Int,
    val name: String,
    val email: String,
    @ColumnInfo(name = "subsidiary_id") val subsidiaryId: Int?,
    @ColumnInfo(name = "room_id") val roomId: Int?,
    @ColumnInfo(name = "role_id") val roleId: Int?,
    @ColumnInfo(name = "role_name") val roleName: String,
    @ColumnInfo(name = "personnel_type_id") val personnelTypeId: Int?,
    val labor: String,
    @ColumnInfo(name = "schedule_id") val scheduleId: Int?,
    val horario: String,


)

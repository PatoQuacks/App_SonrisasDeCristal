package mx.tec.app_sonrisas.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "empleados")
data class EmpleadoLocal(
    @PrimaryKey
    val id: Int,               // ID real del empleado en la API
    val nombre: String,
    val trabajo: String,
    val sucursalId: Int? = null,
    val scheduleId: Int? = null,
    val roomId: Int? = null
)

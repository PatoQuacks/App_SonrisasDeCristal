package mx.tec.app_sonrisas.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AsistenciaDao {

    @Insert
    suspend fun insertar(asistencia: AsistenciaEntity): Long

    @Update
    suspend fun actualizar(asistencia: AsistenciaEntity)

    @Query("SELECT * FROM asistencias WHERE work_date = :workDate")
    fun obtenerPorFecha(workDate: String): Flow<List<AsistenciaEntity>>

    @Query("SELECT * FROM asistencias WHERE employee_id = :employeeId AND work_date = :workDate LIMIT 1")
    suspend fun buscarPorEmpleadoYFecha(employeeId: Int, workDate: String): AsistenciaEntity?

    @Query("SELECT * FROM asistencias WHERE sincronizada = 0")
    suspend fun pendientes(): List<AsistenciaEntity>
}
package mx.tec.app_sonrisas.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AsistenciaDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(asistencia: AsistenciaLocal)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodas(asistencias: List<AsistenciaLocal>)

    @Update
    suspend fun actualizar(asistencia: AsistenciaLocal)

    @Delete
    suspend fun eliminar(asistencia: AsistenciaLocal)

    @Query("SELECT * FROM asistencias WHERE work_date = :workDate ORDER BY occurred_at DESC")
    fun obtenerPorFecha(workDate: String): Flow<List<AsistenciaLocal>>

    @Query("SELECT * FROM asistencias WHERE employee_id = :employeeId ORDER BY work_date DESC")
    fun obtenerPorEmpleado(employeeId: Int): Flow<List<AsistenciaLocal>>

    @Query("SELECT * FROM asistencias WHERE sync = 0")
    suspend fun pendientes(): List<AsistenciaLocal>

    @Query("SELECT COUNT(*) FROM asistencias WHERE sync = 0")
    fun contarPendientes(): Flow<Int>

    @Query("UPDATE asistencias SET sync = 1, server_id = :serverId WHERE client_uuid = :clientUuid")
    suspend fun marcarSincronizada(clientUuid: String, serverId: Int?)
}

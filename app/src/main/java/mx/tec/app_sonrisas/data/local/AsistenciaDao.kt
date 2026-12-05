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

    @Query("SELECT * FROM asistencias WHERE sync = 0 ORDER BY work_date ASC, occurred_at ASC")
    suspend fun pendientes(): List<AsistenciaLocal>

    @Query(
        "SELECT * FROM asistencias " +
        "WHERE sync = 0 AND (registered_by = :usuarioId OR registered_by IS NULL) " +
        "ORDER BY work_date ASC, occurred_at ASC"
    )
    suspend fun pendientesDe(usuarioId: Int): List<AsistenciaLocal>

    @Query(
        "SELECT * FROM asistencias " +
        "WHERE employee_id = :employeeId AND work_date = :workDate AND status != 'EXITED' " +
        "LIMIT 1"
    )
    suspend fun obtenerEntradaPorEmpleadoYFecha(employeeId: Int, workDate: String): AsistenciaLocal?

    @Query(
        "SELECT * FROM asistencias " +
        "WHERE employee_id = :employeeId AND work_date = :workDate AND status = 'EXITED' " +
        "LIMIT 1"
    )
    suspend fun obtenerSalidaPorEmpleadoYFecha(employeeId: Int, workDate: String): AsistenciaLocal?

    @Query("DELETE FROM asistencias WHERE sync = 1 AND work_date < :hoy")
    suspend fun limpiarSincronizadasAnteriores(hoy: String)

    @Query("DELETE FROM asistencias WHERE sync = 1")
    suspend fun limpiarSincronizadas()

    @Query("SELECT COUNT(*) FROM asistencias WHERE sync = 0")
    fun contarPendientes(): Flow<Int>

    @Query(
        "SELECT COUNT(*) FROM asistencias " +
        "WHERE sync = 0 AND (registered_by = :usuarioId OR registered_by IS NULL)"
    )
    fun contarPendientesDe(usuarioId: Int): Flow<Int>

    @Query("UPDATE asistencias SET sync = 1, server_id = :serverId WHERE client_uuid = :clientUuid")
    suspend fun marcarSincronizada(clientUuid: String, serverId: Int?)
}

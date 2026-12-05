package mx.tec.app_sonrisas.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface EmpleadoDao {

    @Upsert
    suspend fun insertar(empleado: EmpleadoLocal)

    @Upsert
    suspend fun insertarTodos(empleados: List<EmpleadoLocal>)

    @Query("SELECT * FROM empleados ORDER BY nombre ASC")
    fun obtenerTodos(): Flow<List<EmpleadoLocal>>

    @Query("SELECT * FROM empleados WHERE sucursalId = :sucursalId ORDER BY nombre ASC")
    fun obtenerPorSucursal(sucursalId: Int): Flow<List<EmpleadoLocal>>

    @Query(
        "SELECT * FROM empleados " +
        "WHERE sucursalId = :sucursalId AND scheduleId = :scheduleId " +
        "ORDER BY nombre ASC"
    )
    fun obtenerPorSucursalYTurno(sucursalId: Int, scheduleId: Int): Flow<List<EmpleadoLocal>>

    @Query("SELECT * FROM empleados WHERE scheduleId = :scheduleId ORDER BY nombre ASC")
    fun obtenerPorTurno(scheduleId: Int): Flow<List<EmpleadoLocal>>

    @Query("SELECT * FROM empleados WHERE id = :id")
    suspend fun buscarPorId(id: Int): EmpleadoLocal?

    @Query("SELECT * FROM empleados WHERE nombre LIKE '%' || :texto || '%' ORDER BY nombre ASC")
    fun buscar(texto: String): Flow<List<EmpleadoLocal>>

    @Query(
        "SELECT * FROM empleados " +
        "WHERE sucursalId = :sucursalId AND nombre LIKE '%' || :texto || '%' " +
        "ORDER BY nombre ASC"
    )
    fun buscarPorSucursal(sucursalId: Int, texto: String): Flow<List<EmpleadoLocal>>

    @Query("DELETE FROM empleados")
    suspend fun eliminarTodos()

    @Transaction
    suspend fun reemplazarTodos(empleados: List<EmpleadoLocal>) {
        eliminarTodos()
        insertarTodos(empleados)
    }

    @Query("DELETE FROM empleados WHERE sucursalId = :sucursalId")
    suspend fun eliminarPorSucursal(sucursalId: Int)

    @Query("DELETE FROM empleados WHERE sucursalId = :sucursalId AND id NOT IN (:ids)")
    suspend fun eliminarFueraDeLista(sucursalId: Int, ids: List<Int>)

    @Transaction
    suspend fun reemplazarPorSucursal(sucursalId: Int, empleados: List<EmpleadoLocal>) {
        if (empleados.isEmpty()) {
            eliminarPorSucursal(sucursalId)
        } else {
            insertarTodos(empleados)
            eliminarFueraDeLista(sucursalId, empleados.map { it.id })
        }
    }

    @Query("DELETE FROM empleados")
    suspend fun limpiarTodos()
}

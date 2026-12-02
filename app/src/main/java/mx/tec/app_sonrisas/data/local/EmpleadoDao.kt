package mx.tec.app_sonrisas.data.local
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EmpleadoDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(empleado: EmpleadoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodos(empleados: List<EmpleadoEntity>)

    @Query("SELECT * FROM empleados ORDER BY name")
    fun obtenerTodos(): Flow<List<EmpleadoEntity>>

    @Query("SELECT * FROM empleados WHERE room_id = :roomId ORDER BY name")
    fun obtenerPorSala(roomId: Int): Flow<List<EmpleadoEntity>>

    @Query("SELECT * FROM empleados WHERE id = :id")
    suspend fun buscarPorId(id: Int): EmpleadoEntity?

    @Query("DELETE FROM empleados WHERE id = :id")
    suspend fun eliminarPorId(id: Int)

    @Query("SELECT COUNT(*) FROM empleados")
    suspend fun contar(): Int




}
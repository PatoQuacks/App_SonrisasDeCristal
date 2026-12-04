package mx.tec.app_sonrisas.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EmpleadoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(empleado: EmpleadoLocal)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodos(empleados: List<EmpleadoLocal>)

    @Query("SELECT * FROM empleados ORDER BY nombre ASC")
    fun obtenerTodos(): Flow<List<EmpleadoLocal>>

    @Query("SELECT * FROM empleados WHERE id = :id")
    suspend fun buscarPorId(id: Int): EmpleadoLocal?

    @Query("SELECT * FROM empleados WHERE nombre LIKE '%' || :texto || '%' ORDER BY nombre ASC")
    fun buscar(texto: String): Flow<List<EmpleadoLocal>>
}

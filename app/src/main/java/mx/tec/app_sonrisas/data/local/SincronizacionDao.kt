package mx.tec.app_sonrisas.data.local


import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SincronizacionDao {

    @Insert
    suspend fun insertar(registro: SincronizacionEntity)

    @Update
    suspend fun actualizar(registro: SincronizacionEntity)

    @Query("SELECT * FROM sincronizaciones WHERE sincronizado = 0")
    suspend fun obtenerPendientes(): List<SincronizacionEntity>

    @Query("SELECT * FROM sincronizaciones WHERE asistencia_id = :asistenciaId LIMIT 1")
    suspend fun buscarPorAsistencia(asistenciaId: Int): SincronizacionEntity?

    @Query("SELECT * FROM sincronizaciones ORDER BY id DESC")
    fun observarHistorial(): Flow<List<SincronizacionEntity>>

    @Query("SELECT COUNT(*) FROM sincronizaciones WHERE sincronizado = 0")
    fun contarPendientes(): Flow<Int>
}
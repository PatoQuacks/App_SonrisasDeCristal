package mx.tec.app_sonrisas.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import mx.tec.app_sonrisas.data.model.EstadoAsistenciaPersonal
import mx.tec.app_sonrisas.data.model.IncidenciaApi
import mx.tec.app_sonrisas.data.repository.AsistenciaSucursalRepository
import mx.tec.app_sonrisas.data.repository.CoordinadoresRepository
import retrofit2.HttpException
import java.time.LocalDate

data class Coordinador(
    val id: Int,
    val nombre: String,
    val area: String,
    val empleadosACargo: Int?,
    val presentesHoy: Int?,
    val totalIncidentes: Int,
)

class ResponsableViewModel(
    private val repositorio: CoordinadoresRepository = CoordinadoresRepository(),
    private val asistencia: AsistenciaSucursalRepository = AsistenciaSucursalRepository(),
) : ViewModel() {
    val nombreResponsable = "Carlos"
    val plantel = "Plantel A"

    var coordinadores by mutableStateOf(emptyList<Coordinador>())
        private set
    var cargandoCoordinadores by mutableStateOf(true)
        private set
    var errorCoordinadores by mutableStateOf<String?>(null)
        private set
    var incidentes by mutableStateOf(emptyMap<Int, Result<List<IncidenciaApi>>>())
        private set

    private var ambito: Pair<String?, Int?>? = null
    private var coordinadorSeleccionadoId by mutableStateOf<Int?>(null)

    val coordinadorSeleccionado: Coordinador?
        get() = coordinadores.firstOrNull { it.id == coordinadorSeleccionadoId }

    val gruposDePermisos = listOf(
        "Personal" to listOf(
            "Ver listado de empleados",
            "Tomar asistencia",
            "Registrar incidencias",
            "Justificar faltas y retardos",
        ),
        "Turnos" to listOf("Editar turnos de su equipo"),
        "Información" to listOf("Descargar reportes del día", "Ver datos personales"),
    )
    private val permisos = gruposDePermisos.flatMap { (_, lista) -> lista }
    val totalPermisos = permisos.size
    val permisosDemostracion = permisos.take(5).toSet()

    suspend fun cargarCoordinadores(token: String?, sucursalId: Int?, fecha: LocalDate) {
        val nuevoAmbito = token to sucursalId
        if (ambito != nuevoAmbito) {
            coordinadores = emptyList()
            incidentes = emptyMap()
            coordinadorSeleccionadoId = null
            ambito = nuevoAmbito
        }

        cargandoCoordinadores = true
        errorCoordinadores = null
        try {
            if (token.isNullOrBlank() || sucursalId == null) {
                errorCoordinadores = "Se necesita una sesión con sucursal para consultar coordinadores."
                return
            }

            val lista = repositorio.obtener(token, sucursalId).distinctBy { it.id }
            coordinadores = if (lista.isEmpty()) emptyList() else coroutineScope {
                val horarios = async {
                    cargarDatoComplementario { asistencia.obtenerHorarios(token).associate { it.id to it.nombre } }
                }
                val asistenciaPorSala = async {
                    cargarDatoComplementario {
                        asistencia.obtenerAsistencia(token, sucursalId, fecha)
                            .filter { it.empleado.subsidiaryId == sucursalId }
                            .groupBy { it.empleado.roomId }
                    }
                }
                val nombresTurnos = horarios.await().orEmpty()
                val filasPorSala = asistenciaPorSala.await()
                val fechaTrabajo = fecha.toString()

                lista.map { coordinador ->
                    val filas = filasPorSala?.let { consultar ->
                        coordinador.salaId?.let { consultar[it].orEmpty() }
                    }
                    val presentes = filas?.filter { fila ->
                        fila.registros.any { registro ->
                            registro.fecha == fechaTrabajo &&
                                (registro.estado == EstadoAsistenciaPersonal.ON_TIME ||
                                    registro.estado == EstadoAsistenciaPersonal.LATE)
                        }
                    }
                    Coordinador(
                        id = coordinador.id,
                        nombre = coordinador.nombre,
                        area = nombresTurnos[coordinador.turnoId] ?: "Turno sin información",
                        empleadosACargo = filas?.distinctBy { it.empleado.id }?.size,
                        presentesHoy = presentes?.distinctBy { it.empleado.id }?.size,
                        totalIncidentes = coordinador.totalIncidentes,
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errorCoordinadores = when ((e as? HttpException)?.code()) {
                401 -> "La sesión expiró. Vuelve a iniciar sesión."
                403 -> "Tu cuenta no tiene permiso para consultar coordinadores."
                else -> "No se pudieron cargar los coordinadores. Toca para reintentar."
            }
        } finally {
            cargandoCoordinadores = false
        }
    }

    fun seleccionarCoordinador(id: Int) {
        coordinadorSeleccionadoId = id
    }

    suspend fun cargarIncidentes(token: String?, coordinadorId: Int) {
        val alcance = ambito ?: return
        if (token.isNullOrBlank() || alcance.first != token ||
            coordinadores.none { it.id == coordinadorId && it.totalIncidentes > 0 }
        ) return

        incidentes = incidentes - coordinadorId
        val resultado = try {
            Result.success(repositorio.obtenerIncidentes(token, coordinadorId).distinctBy { it.id })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
        if (ambito == alcance) incidentes = incidentes + (coordinadorId to resultado)
    }

    private suspend fun <T> cargarDatoComplementario(cargar: suspend () -> T): T? = try {
        cargar()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
}

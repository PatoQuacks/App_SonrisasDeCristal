package mx.tec.app_sonrisas.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import mx.tec.app_sonrisas.data.model.EstadoAsistenciaPersonal
import mx.tec.app_sonrisas.data.model.IncidenciaApi
import mx.tec.app_sonrisas.data.repository.AsistenciaSucursalRepository
import mx.tec.app_sonrisas.data.repository.CoordinadoresRepository
import retrofit2.HttpException
import java.time.LocalDate

private const val PERMISO_REGISTRAR_ASISTENCIA = "write.attendance.local"

enum class PermisoCoordinador(val clave: String, val etiqueta: String) {
    TOMAR_ASISTENCIA("read.attendance.local", "Tomar asistencia"),
    CREAR_CAPACITACIONES("write.capacitation.local", "Crear capacitaciones"),
    REGISTRAR_INCIDENCIAS("write.incident.local", "Registrar incidencias"),
}

data class Coordinador(
    val id: Int,
    val nombre: String,
    val area: String,
    val empleadosACargo: Int?,
    val presentesHoy: Int?,
    val totalIncidentes: Int,
    val permisos: Map<String, Boolean>? = null,
) {
    val permisosActivos: Set<PermisoCoordinador>?
        get() = permisos?.let { valores ->
            PermisoCoordinador.entries.filter { valores[it.clave] == true }.toSet()
        }
}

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
    var guardandoPermisos by mutableStateOf(false)
        private set
    var errorPermisos by mutableStateOf<String?>(null)
        private set

    private var ambito: Pair<String?, Int?>? = null
    private var coordinadorSeleccionadoId by mutableStateOf<Int?>(null)

    val coordinadorSeleccionado: Coordinador?
        get() = coordinadores.firstOrNull { it.id == coordinadorSeleccionadoId }

    suspend fun cargarCoordinadores(token: String?, sucursalId: Int?, fecha: LocalDate) {
        val nuevoAmbito = token to sucursalId
        if (ambito != nuevoAmbito) {
            coordinadores = emptyList()
            incidentes = emptyMap()
            coordinadorSeleccionadoId = null
            errorPermisos = null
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
                val permisos = async {
                    cargarDatoComplementario { repositorio.obtenerPermisos(token, sucursalId) }
                }
                val nombresTurnos = horarios.await().orEmpty()
                val filasPorSala = asistenciaPorSala.await()
                val permisosPorId = permisos.await().orEmpty()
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
                        permisos = permisosPorId[coordinador.id],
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
        errorPermisos = null
    }

    fun guardarPermisos(
        token: String?,
        coordinadorId: Int,
        activos: Set<PermisoCoordinador>,
        onGuardado: () -> Unit,
    ) {
        val alcance = ambito ?: return
        val coordinador = coordinadorSeleccionado ?: return
        if (token.isNullOrBlank() || alcance.first != token || coordinador.id != coordinadorId ||
            cargandoCoordinadores || guardandoPermisos
        ) return

        val permisosActuales = coordinador.permisos ?: return
        val editables = PermisoCoordinador.entries
        if (editables.none { (permisosActuales[it.clave] == true) != (it in activos) }) return

        // El PUT reemplaza las denegaciones. Conserva las que la API devuelve fuera de la pantalla.
        val clavesVisibles = PermisoCoordinador.entries.map { it.clave }.toSet()
        val otrasDenegaciones = permisosActuales.filter { (clave, activo) ->
            clave !in clavesVisibles && clave != PERMISO_REGISTRAR_ASISTENCIA && !activo
        }.keys
        val denegados = editables.filterNot { it in activos }.map { it.clave } + otrasDenegaciones

        guardandoPermisos = true
        errorPermisos = null
        viewModelScope.launch {
            val confirmados = try {
                repositorio.actualizarPermisos(token, coordinadorId, denegados)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (ambito == alcance && coordinadorSeleccionadoId == coordinadorId) {
                    errorPermisos = when ((e as? HttpException)?.code()) {
                        401 -> "La sesión expiró. Vuelve a iniciar sesión."
                        403 -> "Tu cuenta no tiene permiso para modificar estos permisos."
                        404 -> "El coordinador ya no está disponible."
                        400, 422 -> "La API rechazó los permisos seleccionados."
                        else -> "No se pudieron confirmar los cambios. Intenta de nuevo."
                    }
                }
                return@launch
            } finally {
                guardandoPermisos = false
            }

            if (ambito == alcance) {
                coordinadores = coordinadores.map {
                    if (it.id == coordinadorId) it.copy(permisos = confirmados) else it
                }
                if (coordinadorSeleccionadoId == coordinadorId) onGuardado()
            }
        }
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

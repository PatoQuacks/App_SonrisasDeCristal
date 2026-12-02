package mx.tec.app_sonrisas.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import mx.tec.app_sonrisas.data.model.CrearIncidenciaRequest
import mx.tec.app_sonrisas.data.model.Employee
import mx.tec.app_sonrisas.data.model.IncidenciasResponse
import mx.tec.app_sonrisas.data.model.TipoIncidencia
import mx.tec.app_sonrisas.data.repository.AmbitoIncidenciasLocal
import mx.tec.app_sonrisas.data.repository.DetalleIncidenciaLocal
import mx.tec.app_sonrisas.data.repository.EmpleadoRepository
import mx.tec.app_sonrisas.data.repository.IncidenciasLocalRepository
import mx.tec.app_sonrisas.data.repository.IncidenciasRepository
import retrofit2.HttpException
import java.io.IOException
import java.time.LocalDate

sealed interface IncidenciasUiState {
    data object Cargando : IncidenciasUiState
    data class Disponible(
        val historial: IncidenciasResponse,
        val detallesLocales: Map<Int, DetalleIncidenciaLocal>,
        val errorLecturaLocal: Boolean = false,
    ) : IncidenciasUiState
    data class Error(val mensaje: String) : IncidenciasUiState
}

sealed interface FormularioIncidenciaUiState {
    data object Cargando : FormularioIncidenciaUiState
    data class Disponible(
        val tipos: List<TipoIncidencia>,
        val empleados: List<Employee>,
    ) : FormularioIncidenciaUiState
    data class Error(val mensaje: String) : FormularioIncidenciaUiState
}

class IncidenciasViewModel(app: Application) : AndroidViewModel(app) {
    private val repositorio = IncidenciasRepository()
    private val empleadosRepositorio = EmpleadoRepository()
    private val repositorioLocal = IncidenciasLocalRepository(app)

    var estado: IncidenciasUiState by mutableStateOf(IncidenciasUiState.Cargando)
        private set
    var formulario: FormularioIncidenciaUiState by mutableStateOf(FormularioIncidenciaUiState.Cargando)
        private set
    var guardando by mutableStateOf(false)
        private set
    var guardado by mutableStateOf(false)
        private set
    var errorGuardar by mutableStateOf<String?>(null)
        private set

    private data class GuardadoLocalPendiente(
        val ambito: AmbitoIncidenciasLocal,
        val id: Int,
        val detalle: DetalleIncidenciaLocal,
    )

    private var pendiente by mutableStateOf<GuardadoLocalPendiente?>(null)
    val guardadoLocalPendiente: Boolean
        get() = pendiente != null

    private var consulta: Job? = null
    private var consultaFormulario: Job? = null

    fun cargar(token: String?, ambito: AmbitoIncidenciasLocal) {
        consulta?.cancel()
        if (token.isNullOrBlank()) {
            estado = IncidenciasUiState.Error("Inicia sesión para consultar las incidencias.")
            return
        }

        estado = IncidenciasUiState.Cargando
        consulta = viewModelScope.launch {
            estado = try {
                val historial = repositorio.obtener(token)
                try {
                    val detalles = repositorioLocal.obtener(ambito, historial.incidencias.map { it.id })
                    IncidenciasUiState.Disponible(historial, detalles)
                } catch (_: IOException) {
                    IncidenciasUiState.Disponible(historial, emptyMap(), errorLecturaLocal = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val mensaje = when ((e as? HttpException)?.code()) {
                    401 -> "Tu sesión venció. Vuelve a iniciar sesión."
                    403 -> "Tu cuenta no tiene permiso para consultar las incidencias."
                    else -> "No se pudieron cargar las incidencias."
                }
                IncidenciasUiState.Error(mensaje)
            }
        }
    }

    fun prepararFormulario() {
        if (guardadoLocalPendiente) return
        consultaFormulario?.cancel()
        formulario = FormularioIncidenciaUiState.Cargando
        guardado = false
        errorGuardar = null
    }

    fun cargarFormulario(token: String?, sucursalId: Int?) {
        if (guardadoLocalPendiente) return
        consultaFormulario?.cancel()
        if (token.isNullOrBlank()) {
            formulario = FormularioIncidenciaUiState.Error("Inicia sesión para registrar incidencias.")
            return
        }

        formulario = FormularioIncidenciaUiState.Cargando
        consultaFormulario = viewModelScope.launch {
            formulario = try {
                coroutineScope {
                    val tipos = async { repositorio.obtenerTipos(token) }
                    val empleados = async { empleadosRepositorio.getEmpleados(token, sucursalId) }
                    FormularioIncidenciaUiState.Disponible(tipos.await(), empleados.await())
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val mensaje = when ((e as? HttpException)?.code()) {
                    401 -> "Tu sesión venció. Vuelve a iniciar sesión."
                    403 -> "Tu cuenta no tiene permiso para consultar los tipos o el personal."
                    else -> "No se pudieron cargar los tipos de incidencia y el personal."
                }
                FormularioIncidenciaUiState.Error(mensaje)
            }
        }
    }

    fun guardar(
        token: String?,
        ambito: AmbitoIncidenciasLocal,
        tipoId: Int,
        empleadosIds: List<Int>,
        descripcion: String,
        fecha: LocalDate,
    ) {
        if (guardando || guardado || guardadoLocalPendiente) return
        if (token.isNullOrBlank()) {
            errorGuardar = "Inicia sesión para registrar incidencias."
            return
        }
        val opciones = formulario as? FormularioIncidenciaUiState.Disponible ?: return
        if (tipoId <= 0 || opciones.tipos.none { it.id == tipoId }) {
            errorGuardar = "Selecciona un tipo de incidencia."
            return
        }
        val ids = empleadosIds.distinct()
        val idsDisponibles = opciones.empleados.map { it.id }.toSet()
        if (ids.isEmpty() || ids.any { it <= 0 || it !in idsDisponibles }) {
            errorGuardar = "Selecciona al menos un empleado de la lista."
            return
        }
        val detalle = DetalleIncidenciaLocal(descripcion.trim(), fecha)
        if (detalle.descripcion.isBlank()) {
            errorGuardar = "Escribe la descripción del incidente."
            return
        }

        errorGuardar = null
        guardando = true
        viewModelScope.launch {
            try {
                val id = repositorio.crear(token, CrearIncidenciaRequest(tipoId, ids))
                pendiente = GuardadoLocalPendiente(ambito, id, detalle)
                finalizarGuardadoLocal(token)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorGuardar = when ((e as? HttpException)?.code()) {
                    400, 404, 422 -> "Revisa el tipo de incidencia y los empleados seleccionados."
                    401 -> "Tu sesión venció. Vuelve a iniciar sesión."
                    403 -> "Tu cuenta no tiene permiso para registrar incidencias con esta selección."
                    else -> "No se pudo guardar la incidencia."
                }
            } finally {
                guardando = false
            }
        }
    }

    fun reintentarGuardadoLocal(token: String?) {
        if (guardando || !guardadoLocalPendiente) return
        guardando = true
        viewModelScope.launch {
            try {
                finalizarGuardadoLocal(token)
            } finally {
                guardando = false
            }
        }
    }

    private suspend fun finalizarGuardadoLocal(token: String?) {
        val registro = pendiente ?: return
        try {
            repositorioLocal.guardar(registro.ambito, registro.id, registro.detalle)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            errorGuardar = "La incidencia ya quedó registrada. Reintenta guardar la descripción y la fecha."
            cargar(token, registro.ambito)
            return
        }
        pendiente = null
        errorGuardar = null
        guardado = true
        cargar(token, registro.ambito)
    }
}

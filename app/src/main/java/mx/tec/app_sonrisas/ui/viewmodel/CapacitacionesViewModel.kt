package mx.tec.app_sonrisas.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import mx.tec.app_sonrisas.data.model.CapacitacionEmpleado
import mx.tec.app_sonrisas.data.model.CrearCapacitacionRequest
import mx.tec.app_sonrisas.data.repository.CapacitacionesRepository
import retrofit2.HttpException

class CapacitacionesViewModel(
    private val repositorio: CapacitacionesRepository = CapacitacionesRepository(),
) : ViewModel() {
    var capacitaciones by mutableStateOf(emptyList<CapacitacionEmpleado>())
        private set
    var cargando by mutableStateOf(true)
        private set
    var errorCarga by mutableStateOf<String?>(null)
        private set
    var guardando by mutableStateOf(false)
        private set
    var errorGuardar by mutableStateOf<String?>(null)
        private set
    var guardado by mutableStateOf(false)
        private set

    private var consulta: Job? = null

    fun cargar(token: String?, sucursalId: Int?) {
        consulta?.cancel()
        errorCarga = null
        if (token.isNullOrBlank() || sucursalId == null) {
            capacitaciones = emptyList()
            cargando = false
            errorCarga = if (token.isNullOrBlank()) {
                "Vuelve a iniciar sesión para consultar las capacitaciones."
            } else {
                "Tu cuenta no tiene una sucursal asignada."
            }
            return
        }

        cargando = true
        consulta = viewModelScope.launch {
            try {
                capacitaciones = repositorio.obtener(token, sucursalId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorCarga = when ((e as? HttpException)?.code()) {
                    401 -> "Tu sesión venció. Vuelve a iniciar sesión."
                    403 -> "Tu cuenta no tiene permiso para consultar las capacitaciones."
                    else -> "No se pudieron cargar las capacitaciones de la sucursal."
                }
            }
            cargando = false
        }
    }

    fun prepararFormulario() {
        errorGuardar = null
        guardado = false
    }

    fun guardar(token: String, datos: CrearCapacitacionRequest) {
        if (guardando || guardado) return
        guardando = true
        errorGuardar = null
        viewModelScope.launch {
            val creada = try {
                repositorio.crear(token, datos)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorGuardar = when ((e as? HttpException)?.code()) {
                    400, 422 -> "Revisa el nombre, la descripción y las fechas."
                    401 -> "Tu sesión venció. Vuelve a iniciar sesión."
                    403 -> "Tu cuenta no tiene permiso para agregar capacitaciones."
                    else -> "No se pudo guardar la capacitación."
                }
                guardando = false
                return@launch
            }
            capacitaciones = listOf(creada) + capacitaciones.filterNot { it.id == creada.id }
            guardando = false
            guardado = true
            cargar(token, datos.sucursalId)
        }
    }
}

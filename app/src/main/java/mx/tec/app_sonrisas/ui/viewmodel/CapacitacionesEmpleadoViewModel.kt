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
import mx.tec.app_sonrisas.data.repository.CapacitacionesEmpleadoRepository
import retrofit2.HttpException

sealed interface CapacitacionesEmpleadoUiState {
    data object Cargando : CapacitacionesEmpleadoUiState
    data class Disponible(val capacitaciones: List<CapacitacionEmpleado>) : CapacitacionesEmpleadoUiState
    data class Error(val mensaje: String) : CapacitacionesEmpleadoUiState
}

class CapacitacionesEmpleadoViewModel(
    private val repository: CapacitacionesEmpleadoRepository = CapacitacionesEmpleadoRepository(),
) : ViewModel() {
    var estado: CapacitacionesEmpleadoUiState by mutableStateOf(CapacitacionesEmpleadoUiState.Cargando)
        private set

    private var consulta: Job? = null

    fun cargar(token: String?) {
        consulta?.cancel()
        if (token.isNullOrBlank()) {
            estado = CapacitacionesEmpleadoUiState.Error("Vuelve a iniciar sesión para ver tus capacitaciones.")
            return
        }

        estado = CapacitacionesEmpleadoUiState.Cargando
        consulta = viewModelScope.launch {
            estado = try {
                CapacitacionesEmpleadoUiState.Disponible(repository.obtenerCapacitaciones(token))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val mensaje = when ((e as? HttpException)?.code()) {
                    401 -> "Tu sesión venció. Vuelve a iniciar sesión."
                    403 -> "Tu cuenta no tiene permiso para consultar las capacitaciones."
                    else -> "No se pudieron cargar tus capacitaciones."
                }
                CapacitacionesEmpleadoUiState.Error(mensaje)
            }
        }
    }
}

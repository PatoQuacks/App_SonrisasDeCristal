package mx.tec.app_sonrisas.ui.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import mx.tec.app_sonrisas.data.model.ReporteAsistencia
import mx.tec.app_sonrisas.data.model.Sucursal
import mx.tec.app_sonrisas.data.repository.DirectorRepository

data class DirectorUiState(
    val sucursales: List<Sucursal> = emptyList(),
    val mesesDisponibles: List<String> = emptyList(),
    val reporteAsistencia: ReporteAsistencia? = null,
    val sucursalSeleccionadaFiltro: String = "Todas las estancias",
    val mesSeleccionadoFiltro: String = "Mes en curso",
    val isLoading: Boolean = false
)

class DirectorViewModel : ViewModel() {

    private val repository = DirectorRepository()

    private val _uiState = MutableStateFlow(DirectorUiState())
    val uiState: StateFlow<DirectorUiState> = _uiState.asStateFlow()

    init {
        cargarDatos()
    }

    fun cargarDatos() {
        val listaSucursales = repository.getSucursales()
        val meses = repository.getMesesDisponibles()
        val estadoInicial = _uiState.value
        val reporteInicial = repository.getReporteAsistencia(
            sucursalId = estadoInicial.sucursalSeleccionadaFiltro,
            mes = estadoInicial.mesSeleccionadoFiltro
        )

        _uiState.update { currentState ->
            currentState.copy(
                sucursales = listaSucursales,
                mesesDisponibles = meses,
                reporteAsistencia = reporteInicial
            )
        }
    }

    fun seleccionarSucursal(nombreSucursal: String) {
        _uiState.update { it.copy(sucursalSeleccionadaFiltro = nombreSucursal) }
        actualizarReporteFiltrado()
    }

    fun seleccionarMes(mes: String) {
        _uiState.update { it.copy(mesSeleccionadoFiltro = mes) }
        actualizarReporteFiltrado()
    }

    private fun actualizarReporteFiltrado() {
        val estadoActual = _uiState.value
        val reporteActualizado = repository.getReporteAsistencia(
            sucursalId = estadoActual.sucursalSeleccionadaFiltro,
            mes = estadoActual.mesSeleccionadoFiltro
        )
        _uiState.update { it.copy(reporteAsistencia = reporteActualizado) }
    }
}
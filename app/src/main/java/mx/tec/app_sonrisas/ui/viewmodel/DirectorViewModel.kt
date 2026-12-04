package mx.tec.app_sonrisas.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.tec.app_sonrisas.data.model.AsistenciaReporteDto
import mx.tec.app_sonrisas.data.model.CoberturaDto
import mx.tec.app_sonrisas.data.model.ReporteDiaDto
import mx.tec.app_sonrisas.data.model.ReporteTotalDto
import mx.tec.app_sonrisas.data.model.RotacionDto
import mx.tec.app_sonrisas.data.model.SubsidiaryDto
import mx.tec.app_sonrisas.data.remote.RetrofitClient
import mx.tec.app_sonrisas.data.repository.DirectorRepository
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private fun generarUltimosMeses(cantidad: Int = 6): List<String> {
    val localeEs = Locale("es", "MX")
    val hoy = YearMonth.now()
    return (0 until cantidad).map { offset ->
        val ym = hoy.minusMonths(offset.toLong())
        val nombreMes = ym.month.getDisplayName(TextStyle.FULL, localeEs)
            .replaceFirstChar { it.uppercase() }
        "$nombreMes ${ym.year}"
    }
}

data class DirectorUiState(
    val cargando: Boolean = false,
    val error: String? = null,
    val sucursales: List<SubsidiaryDto> = emptyList(),
    val coberturas: List<CoberturaDto> = emptyList(),
    val rotaciones: List<RotacionDto> = emptyList(),
    val asistencias: List<AsistenciaReporteDto> = emptyList(),
    val sucursalSeleccionada: Int? = null,
    val sucursalSeleccionadaNombre: String = "Todas las estancias",
    val fechaInicio: String = LocalDate.now().withDayOfMonth(1).toString(),
    val fechaFin: String = LocalDate.now().toString(),
    val mesesDisponibles: List<String> = generarUltimosMeses(6),
    val mesSeleccionadoFiltro: String = generarUltimosMeses(1).first(),
    val reporteDiario: List<ReporteDiaDto> = emptyList(),
    val reporteTotal: ReporteTotalDto? = null,
    val cargandoReporteDiario: Boolean = false
)

class DirectorViewModel(
    private val repository: DirectorRepository = DirectorRepository(RetrofitClient.api)
) : ViewModel() {

    private val _uiState = MutableStateFlow(DirectorUiState())
    val uiState: StateFlow<DirectorUiState> = _uiState.asStateFlow()

    private var ultimoToken: String = ""

    fun cargarDatos(token: String) {
        val tokenActivo = token.ifBlank { ultimoToken }
        if (tokenActivo.isBlank()) return
        ultimoToken = tokenActivo

        val from = _uiState.value.fechaInicio
        val to = _uiState.value.fechaFin

        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null) }

            val cobDeferred = async { repository.obtenerCobertura(tokenActivo) }
            val subDeferred = async { repository.obtenerSucursales(tokenActivo) }
            val rotDeferred = async { repository.obtenerReporteRotacion(tokenActivo, from, to) }
            val asisDeferred = async { repository.obtenerReporteAsistencia(tokenActivo, from, to) }

            val cob = cobDeferred.await()
            val sub = subDeferred.await()
            val rot = rotDeferred.await()
            val asis = asisDeferred.await()

            val listaSucursales = sub.getOrDefault(emptyList())
            val subsPorId = listaSucursales.associateBy { it.id }

            val primerError = cob.exceptionOrNull()
                ?: rot.exceptionOrNull()
                ?: asis.exceptionOrNull()

            _uiState.update {
                val coberturasEnriquecidas = cob.getOrDefault(it.coberturas).map { c ->
                    val s = subsPorId[c.subsidiaryId]
                    c.copy(
                        subsidiaryName = s?.name ?: c.subsidiaryName,
                        direccion = s?.direction ?: c.direccion,
                        responsable = s?.manager?.name ?: c.responsable
                    )
                }

                val rotacionesEnriquecidas = rot.getOrDefault(emptyList()).map { r ->
                    val s = subsPorId[r.subsidiaryId]
                    r.copy(subsidiaryName = s?.name ?: r.subsidiaryName)
                }

                it.copy(
                    cargando = false,
                    error = primerError?.message,
                    sucursales = listaSucursales.ifEmpty { it.sucursales },
                    coberturas = coberturasEnriquecidas,
                    rotaciones = rotacionesEnriquecidas,
                    asistencias = asis.getOrDefault(emptyList())
                )
            }
        }
    }

    fun seleccionarSucursal(subsidiaryId: Int?, nombre: String) {
        _uiState.update {
            it.copy(
                sucursalSeleccionada = subsidiaryId,
                sucursalSeleccionadaNombre = nombre
            )
        }
    }

    fun seleccionarMes(token: String = "", mesOffset: Int, etiquetaMes: String) {
        val today = LocalDate.now()
        val targetMonth = YearMonth.now().minusMonths(mesOffset.toLong())

        val from = targetMonth.atDay(1).toString()
        val to = if (mesOffset == 0) today.toString() else targetMonth.atEndOfMonth().toString()

        _uiState.update {
            it.copy(
                fechaInicio = from,
                fechaFin = to,
                mesSeleccionadoFiltro = etiquetaMes
            )
        }
        cargarDatos(token.ifBlank { ultimoToken })
    }

    fun actualizarRangoFechas(token: String, from: String, to: String) {
        _uiState.update { it.copy(fechaInicio = from, fechaFin = to) }
        cargarDatos(token)
    }

    fun cargarReporteDiario(
        token: String,
        sucursalId: Int?,
        anio: Int,
        mes: Int
    ) {
        val tokenActivo = token.ifBlank { ultimoToken }

        if (sucursalId == null || tokenActivo.isBlank()) {
            _uiState.update { 
                it.copy(
                    reporteDiario = emptyList(), 
                    reporteTotal = null,
                    cargandoReporteDiario = false
                ) 
            }
            return
        }

        val inicioMes = LocalDate.of(anio, mes, 1)
        val finMes = inicioMes.withDayOfMonth(inicioMes.lengthOfMonth())
        val hoy = LocalDate.now()

        val fechaFin = if (finMes.isAfter(hoy)) hoy else finMes

        viewModelScope.launch {
            _uiState.update { it.copy(cargandoReporteDiario = true) }
            try {
                val auth = if (tokenActivo.startsWith("Bearer ")) tokenActivo else "Bearer $tokenActivo"
                val resp = mx.tec.app_sonrisas.data.remote.RetrofitClient.api.obtenerReporteDiario(
                    auth = auth,
                    from = inicioMes.toString(),
                    to = fechaFin.toString(),
                    sucursalId = sucursalId
                )
                
                _uiState.update {
                    it.copy(
                        reporteDiario = resp.data?.days.orEmpty(),
                        reporteTotal = resp.data?.total,
                        cargandoReporteDiario = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        reporteDiario = emptyList(), 
                        reporteTotal = null,
                        cargandoReporteDiario = false
                    ) 
                }
            }
        }
    }
}

package mx.tec.app_sonrisas.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import mx.tec.app_sonrisas.data.location.EstadoUbicacionAsistencia
import mx.tec.app_sonrisas.data.location.UbicacionAsistencia
import mx.tec.app_sonrisas.data.model.EstadoAsistenciaPersonal
import mx.tec.app_sonrisas.data.model.RegistroAsistenciaPersonal
import mx.tec.app_sonrisas.data.model.SucursalPerfil
import mx.tec.app_sonrisas.data.model.TurnoPersonal
import mx.tec.app_sonrisas.data.repository.AsistenciaEmpleadoRepository
import retrofit2.HttpException
import java.time.LocalDate
import java.time.ZoneId

sealed interface ConsultaAsistencia<out T> {
    data object Cargando : ConsultaAsistencia<Nothing>
    data class Disponible<T>(val datos: T) : ConsultaAsistencia<T>
    data class Error(val mensaje: String) : ConsultaAsistencia<Nothing>
}

data class AsistenciaPersonalDia(
    val fecha: LocalDate,
    val registros: List<RegistroAsistenciaPersonal>,
) {
    val entrada = registros.firstOrNull {
        it.estado == EstadoAsistenciaPersonal.ON_TIME || it.estado == EstadoAsistenciaPersonal.LATE
    }
    val salida = registros.firstOrNull { it.estado == EstadoAsistenciaPersonal.EXITED }
    val ausencia = registros.any { it.estado == EstadoAsistenciaPersonal.ABSENT }
}

data class AsistenciaEmpleadoUiState(
    val hoy: ConsultaAsistencia<AsistenciaPersonalDia> = ConsultaAsistencia.Cargando,
    val turno: ConsultaAsistencia<TurnoPersonal?> = ConsultaAsistencia.Cargando,
    val anterior: ConsultaAsistencia<AsistenciaPersonalDia?> = ConsultaAsistencia.Cargando,
    val guardando: Boolean = false,
    val mensajeRegistro: String? = null,
)

class AsistenciaEmpleadoViewModel(
    private val repository: AsistenciaEmpleadoRepository = AsistenciaEmpleadoRepository(),
) : ViewModel() {
    var estado by mutableStateOf(AsistenciaEmpleadoUiState())
        private set

    var estadoUbicacion by mutableStateOf(EstadoUbicacionAsistencia.SIN_VERIFICAR)
        private set

    private var carga: Job? = null
    private var consultaUbicacion: Job? = null
    private var fechaConsultada: LocalDate? = null

    fun cargar(token: String?, zonaSucursal: ZoneId) {
        if (estado.guardando) return
        carga?.cancel()
        val fechaSucursal = LocalDate.now(zonaSucursal)
        fechaConsultada = fechaSucursal
        estado = AsistenciaEmpleadoUiState()
        if (token.isNullOrBlank()) {
            val error = ConsultaAsistencia.Error("Vuelve a iniciar sesión para consultar tu asistencia.")
            estado = estado.copy(hoy = error, turno = error, anterior = error)
            return
        }

        carga = viewModelScope.launch {
            launch {
                val turno = consultar("No se pudo consultar el turno.") { repository.obtenerTurno(token) }
                estado = estado.copy(turno = turno)
            }
            val hoy = consultar("No se pudo consultar la asistencia de hoy.") {
                consultarHoy(token, fechaSucursal)
            }
            estado = estado.copy(hoy = hoy)

            if (hoy is ConsultaAsistencia.Disponible) {
                val anterior = consultar("No se pudo consultar el último registro.") {
                    val registros = repository.obtenerRegistroAnterior(token, hoy.datos.fecha)
                    registros.firstOrNull()?.let { AsistenciaPersonalDia(LocalDate.parse(it.fecha), registros) }
                }
                estado = estado.copy(anterior = anterior)
            } else if (hoy is ConsultaAsistencia.Error) {
                estado = estado.copy(anterior = ConsultaAsistencia.Error("Historial no disponible."))
            }
        }
    }

    fun verificarUbicacion(ubicacion: UbicacionAsistencia, sucursal: SucursalPerfil?) {
        consultarUbicacion(ubicacion, sucursal)
    }

    fun invalidarUbicacion() {
        consultaUbicacion?.cancel()
        estadoUbicacion = EstadoUbicacionAsistencia.SIN_VERIFICAR
    }

    fun registrar(
        token: String?,
        zonaSucursal: ZoneId,
        ubicacion: UbicacionAsistencia,
        sucursal: SucursalPerfil?,
    ) {
        if (estadoUbicacion != EstadoUbicacionAsistencia.DENTRO || estado.guardando) return
        consultarUbicacion(ubicacion, sucursal) { guardarAsistencia(token, zonaSucursal) }
    }

    private fun consultarUbicacion(
        ubicacion: UbicacionAsistencia,
        sucursal: SucursalPerfil?,
        alConfirmar: () -> Unit = {},
    ) {
        consultaUbicacion?.cancel()
        estadoUbicacion = EstadoUbicacionAsistencia.VERIFICANDO
        consultaUbicacion = viewModelScope.launch {
            val resultado = ubicacion.verificar(sucursal)
            estadoUbicacion = resultado
            if (resultado == EstadoUbicacionAsistencia.DENTRO) alConfirmar()
        }
    }

    private fun guardarAsistencia(token: String?, zonaSucursal: ZoneId) {
        val hoy = (estado.hoy as? ConsultaAsistencia.Disponible)?.datos ?: return
        val fechaSucursal = LocalDate.now(zonaSucursal)
        if (token.isNullOrBlank() || estado.guardando || fechaConsultada != fechaSucursal ||
            hoy.salida != null || (hoy.ausencia && hoy.entrada == null)
        ) return

        estado = estado.copy(guardando = true, mensajeRegistro = null)
        viewModelScope.launch {
            val registro = consultar("No se pudo confirmar el registro.") {
                if (hoy.entrada == null) repository.registrarEntrada(token) else repository.registrarSalida(token)
            }
            val diaGuardado = if (registro is ConsultaAsistencia.Disponible) {
                val nuevo = registro.datos
                val fechaRegistro = LocalDate.parse(nuevo.fecha)
                val registros = if (fechaRegistro == hoy.fecha) hoy.registros else emptyList()
                AsistenciaPersonalDia(fechaRegistro, registros.filterNot { it.id == nuevo.id } + nuevo)
            } else {
                null
            }
            val hoyActualizado = consultar("No se pudo actualizar la asistencia de hoy.") {
                consultarHoy(token, LocalDate.now(zonaSucursal))
            }
            estado = estado.copy(
                hoy = if (hoyActualizado is ConsultaAsistencia.Error && diaGuardado != null) {
                    ConsultaAsistencia.Disponible(diaGuardado)
                } else {
                    hoyActualizado
                },
                guardando = false,
                mensajeRegistro = when {
                    registro is ConsultaAsistencia.Error -> registro.mensaje
                    hoyActualizado is ConsultaAsistencia.Error -> "Registro guardado. No se pudo actualizar la consulta."
                    else -> null
                },
            )

            if (LocalDate.now(zonaSucursal) != fechaSucursal ||
                (diaGuardado != null && diaGuardado.fecha != hoy.fecha)
            ) {
                cargar(token, zonaSucursal)
            }
        }
    }

    private suspend fun consultarHoy(token: String, fechaSucursal: LocalDate): AsistenciaPersonalDia {
        // Omitir date deja que el servidor elija el día de la sucursal.
        val registros = repository.obtenerAsistencia(token)
        val fecha = registros.firstOrNull()?.let { LocalDate.parse(it.fecha) } ?: fechaSucursal
        return AsistenciaPersonalDia(fecha, registros)
    }

    private suspend fun <T> consultar(
        mensaje: String,
        operacion: suspend () -> T,
    ): ConsultaAsistencia<T> = try {
        ConsultaAsistencia.Disponible(operacion())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val detalle = when ((e as? HttpException)?.code()) {
            401 -> "Tu sesión venció. Vuelve a iniciar sesión."
            403 -> "Tu cuenta no tiene permiso para realizar esta operación."
            409 -> "La asistencia cambió. Revisa el estado de hoy."
            else -> mensaje
        }
        ConsultaAsistencia.Error(detalle)
    }
}

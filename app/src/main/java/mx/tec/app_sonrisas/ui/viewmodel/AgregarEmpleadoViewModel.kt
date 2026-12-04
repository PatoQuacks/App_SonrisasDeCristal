package mx.tec.app_sonrisas.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import mx.tec.app_sonrisas.data.model.CrearEmpleadoRequest
import mx.tec.app_sonrisas.data.remote.mensajeApi
import mx.tec.app_sonrisas.data.repository.EmpleadoRepository
import mx.tec.app_sonrisas.navigation.NivelUsuario
import retrofit2.HttpException
import java.io.IOException

private const val MENSAJE_CORREO_EXISTE = "Ya existe un empleado con este correo. Usa otro."
private const val MENSAJE_SESION_EXPIRADA = "Tu sesión expiró. Cierra sesión y vuelve a entrar."

// Lo que captura el formulario "Agregar empleado", con los ids de los catálogos de la base.
// La contraseña NO viaja aquí a propósito: se pasa aparte y solo va en la petición.
data class NuevoEmpleado(
    val nombre: String,
    val correo: String,
    // Ids de GET /personnel-type, GET /room y GET /schedule.
    val tipoPersonalId: Int,
    val salaId: Int,
    val turnoId: Int,
)

// Se crea dentro de la pantalla "Agregar empleado", así que se reinicia cada vez que se abre.
// Da de alta al empleado en la base (POST /employee) y avisa a la pantalla cómo salió.
class AgregarEmpleadoViewModel(
    private val repository: EmpleadoRepository = EmpleadoRepository(),
) : ViewModel() {

    // true mientras se espera a la API (el botón muestra un indicador de carga).
    var guardando by mutableStateOf(false)
        private set

    // Mensaje debajo del campo de correo cuando ese correo ya está registrado.
    var errorCorreo by mutableStateOf<String?>(null)
        private set

    // Errores de conexión o del servidor.
    var errorGeneral by mutableStateOf<String?>(null)
        private set

    // Nombre del empleado que ya quedó en la base: la pantalla lo entrega y regresa a Empleados.
    var empleadoCreado by mutableStateOf<String?>(null)
        private set

    fun limpiarErrorCorreo() {
        errorCorreo = null
    }

    fun empleadoEntregado() {
        empleadoCreado = null
    }

    fun guardar(
        token: String?,
        nuevo: NuevoEmpleado,
        contrasena: String,
        correosRegistrados: Set<String>,
    ) {
        if (guardando) return
        errorCorreo = null
        errorGeneral = null

        // Revisión rápida contra la lista ya cargada; la API vuelve a revisar (409).
        if (nuevo.correo.lowercase() in correosRegistrados) {
            errorCorreo = MENSAJE_CORREO_EXISTE
            return
        }
        if (token.isNullOrBlank()) {
            errorGeneral = MENSAJE_SESION_EXPIRADA
            return
        }

        guardando = true
        viewModelScope.launch {
            try {
                repository.crearEmpleado(
                    token,
                    CrearEmpleadoRequest(
                        nombre = nuevo.nombre,
                        correo = nuevo.correo,
                        contrasena = contrasena,
                        // Quien se da de alta en "Agregar empleado" tiene el rol de empleado.
                        rolId = NivelUsuario.EMPLEADO,
                        tipoPersonalId = nuevo.tipoPersonalId,
                        salaId = nuevo.salaId,
                        turnoId = nuevo.turnoId,
                    ),
                )
                empleadoCreado = nuevo.nombre
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                when (e.code()) {
                    409 -> errorCorreo = MENSAJE_CORREO_EXISTE
                    400 -> errorGeneral = "La API rechazó los datos: " +
                        (e.mensajeApi() ?: "revisa el formulario.")
                    401 -> errorGeneral = MENSAJE_SESION_EXPIRADA
                    403 -> errorGeneral = "Tu cuenta no tiene permiso para dar de alta empleados."
                    404 -> errorGeneral = "La sala elegida ya no existe. Recarga las salas e intenta de nuevo."
                    else -> errorGeneral = "Error del servidor (${e.code()}). Intenta de nuevo."
                }
            } catch (e: IOException) {
                errorGeneral = "No se pudo conectar con el servidor. Revisa tu conexión e intenta de nuevo."
            } catch (e: Exception) {
                errorGeneral = "Error inesperado: ${e.message}"
            } finally {
                guardando = false
            }
        }
    }
}

package mx.tec.app_sonrisas.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import mx.tec.app_sonrisas.data.model.CapacitacionEmpleado
import mx.tec.app_sonrisas.data.model.Employee
import mx.tec.app_sonrisas.data.model.Sala
import mx.tec.app_sonrisas.data.repository.EmpleadoRepository
import mx.tec.app_sonrisas.navigation.NivelUsuario
import retrofit2.HttpException
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.TemporalAdjusters

private const val ID_SUCURSAL_SAN_PEDRO = 1

// Plantilla fija del turno matutino que muestra Inicio (hardcodeada para la demo).
private const val ID_TURNO_MATUTINO = 1
private const val EMPLEADOS_TURNO_MATUTINO = 11

enum class EstadoAsistencia(val letra: String, val etiqueta: String) {
    Presente("P", "Presente"),
    Tardanza("T", "Tardanza"),
    Ausente("A", "Ausente"),
}

data class RegistroAsistencia(
    val estado: EstadoAsistencia,
    val motivo: String = "",
)

data class RegistroIncidencia(
    val id: Int,
    val tipo: String = "",
    val descripcion: String = "",
    val empleadoId: Int? = null,
    val fecha: LocalDate? = null,
) {
    val tieneDatos: Boolean
        get() = tipo.isNotEmpty() || descripcion.isNotBlank() || empleadoId != null || fecha != null
}

// Un renglón de "Turnos de hoy" en Inicio: cuántos del turno llegaron y cuántos son.
data class ResumenTurno(
    val nombre: String,
    val presentes: Int,
    val total: Int,
)

// Los números de la pantalla Inicio, calculados con lo que se registra en la app.
data class ResumenInicio(
    val presentes: Int,
    val tardanzas: Int,
    val ausentes: Int,
    val totalEmpleados: Int,
    val turnos: List<ResumenTurno>,
    val ausenciasSinJustificar: Int,
    val capacitacionesPorVencer: Int,
) {
    // Empleados que ya tienen asistencia del día (presente, tardanza o ausencia).
    val registrados: Int get() = presentes + tardanzas + ausentes
}

class PersonalViewModel(
    private val repository: EmpleadoRepository = EmpleadoRepository(),
) : ViewModel() {
    var empleados: List<Employee> by mutableStateOf(emptyList())
        private set

    var cargandoEmpleados by mutableStateOf(false)
        private set

    var errorEmpleados by mutableStateOf<String?>(null)
        private set

    // Función para cargar los empleados cuando tengas el token de la sesión
    fun cargarEmpleados(token: String) {
        viewModelScope.launch {
            cargandoEmpleados = true
            errorEmpleados = null
            try {
                empleados = repository.getEmpleados(token)
            } catch (e: Exception) {
                android.util.Log.e("PersonalViewModel", "Error al cargar empleados", e)
                errorEmpleados = e.localizedMessage ?: e.message ?: e.toString()
            } finally {
                cargandoEmpleados = false
            }
        }
    }

    // Último ID de empleado usado. Los IDs no se reutilizan al eliminar a alguien, para que
    // un empleado nuevo no "herede" las incidencias o registros de uno que se dio de baja.
    private var ultimoIdEmpleado = empleados.maxOfOrNull { it.id } ?: 0

    val nombresRoles = repository.getNombresRoles()
    val tiposDePersonal = repository.getTiposDePersonal()
    val horarios = repository.getHorarios()

    var salas by mutableStateOf(emptyList<Sala>())
        private set
    var cargandoSalas by mutableStateOf(true)
        private set
    var errorSalas by mutableStateOf<String?>(null)
        private set
    var guardandoSala by mutableStateOf(false)
        private set
    var errorSala by mutableStateOf<String?>(null)
        private set

    private var consultaSalas: Job? = null

    // id -> nombre, para la lista "Sala asignada" de Agregar empleado.
    val nombresSalas: Map<Int, String>
        get() = salas.associate { it.id to it.nombre }

    fun cargarSalas(token: String?) {
        consultaSalas?.cancel()
        if (token.isNullOrBlank()) {
            salas = emptyList()
            cargandoSalas = false
            errorSalas = "Vuelve a iniciar sesión para consultar las salas."
            return
        }

        cargandoSalas = true
        errorSalas = null
        consultaSalas = viewModelScope.launch {
            try {
                salas = repository.listarSalas(token)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorSalas = when ((e as? HttpException)?.code()) {
                    401 -> "Tu sesión venció. Vuelve a iniciar sesión."
                    403 -> "Tu cuenta no tiene permiso para consultar las salas."
                    else -> "No se pudieron cargar las salas."
                }
            }
            cargandoSalas = false
        }
    }

    fun limpiarErrorSala() {
        errorSala = null
    }

    fun agregarSala(token: String?, nombre: String, personalMinimo: Int, onGuardada: () -> Unit) {
        if (guardandoSala) return
        if (token.isNullOrBlank()) {
            errorSala = "Vuelve a iniciar sesión para guardar la sala."
            return
        }

        guardandoSala = true
        errorSala = null
        viewModelScope.launch {
            val sala = try {
                repository.crearSala(token, nombre, personalMinimo)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorSala = when ((e as? HttpException)?.code()) {
                    400 -> "Revisa el nombre y el personal mínimo."
                    401 -> "Tu sesión venció. Vuelve a iniciar sesión."
                    403 -> "Tu cuenta no tiene permiso para crear salas."
                    404 -> "No se encontró la sucursal."
                    409 -> "Ya existe una sala con ese nombre en tu sucursal."
                    else -> "No se pudo confirmar que la sala se guardó."
                }
                null
            } finally {
                guardandoSala = false
            }
            if (sala != null) {
                salas = salas.filterNot { it.id == sala.id } + sala
                cargarSalas(token)
                onGuardada()
            }
        }
    }

    // Nombre del último empleado dado de alta; Empleados muestra el aviso mientras no sea null.
    var empleadoRecienAgregado by mutableStateOf<String?>(null)
        private set

    // Correos ya usados (en minúsculas), para avisar si el usuario ya existe.
    val correosRegistrados: Set<String>
        get() = empleados.map { it.email.lowercase() }.toSet()

    fun agregarEmpleado(nuevo: NuevoEmpleado) {
        val empleado = Employee(
            id = ++ultimoIdEmpleado,
            subsidiaryId = ID_SUCURSAL_SAN_PEDRO,
            roomId = nuevo.roomId,
            // Quien se da de alta en "Agregar empleado" tiene el rol de empleado.
            roleId = NivelUsuario.EMPLEADO,
            scheduleId = nuevo.scheduleId,
            name = nuevo.nombre,
            email = nuevo.correo,
            occupation = nuevo.occupation,
        )
        // Va al inicio de la lista para que se vea en cuanto se regresa a Empleados.
        empleados = listOf(empleado) + empleados
        empleadoRecienAgregado = nuevo.nombre
    }

    fun avisoEmpleadoMostrado() {
        empleadoRecienAgregado = null
    }

    // Da de baja a un empleado: sale de la lista, de la asistencia y salidas
    // guardadas. Sus incidencias se conservan como historial
    // (Incidencias muestra "Empleado #id" cuando la persona ya no está en la lista).
    fun eliminarEmpleado(id: Int) {
        empleados = empleados.filterNot { it.id == id }
        asistenciasPorFecha = asistenciasPorFecha.mapValues { (_, registros) -> registros - id }
        salidasPorFecha = salidasPorFecha.mapValues { (_, salidas) -> salidas - id }
    }

    // La asistencia empieza vacía (Inicio en 0) y se llena con lo que se guarda en Asistencia.
    private var asistenciasPorFecha by mutableStateOf<Map<LocalDate, Map<Int, RegistroAsistencia>>>(emptyMap())

    private var salidasPorFecha by mutableStateOf<Map<LocalDate, Map<Int, LocalDateTime>>>(emptyMap())

    val asistencia: Map<Int, RegistroAsistencia>
        get() = asistenciaDelDia(LocalDate.now())

    var incidencias by mutableStateOf(emptyList<RegistroIncidencia>())
        private set

    fun guardarIncidencias(registros: List<RegistroIncidencia>) {
        incidencias = registros.toList()
    }

    // Resumen para Inicio. Lee estados de Compose (empleados y asistencia), así que Inicio
    // se vuelve a dibujar solo cuando cambian. Las capacitaciones llegan de CapacitacionesViewModel.
    fun resumenDelDia(fecha: LocalDate, capacitaciones: List<CapacitacionEmpleado>): ResumenInicio {
        val idsActuales = empleados.map { it.id }.toSet()
        val registros = asistenciaDelDia(fecha).filterKeys { it in idsActuales }
        fun cuantos(estado: EstadoAsistencia) = registros.values.count { it.estado == estado }

        val llegaron = registros.filterValues {
            it.estado == EstadoAsistencia.Presente || it.estado == EstadoAsistencia.Tardanza
        }.keys
        // Los turnos del catálogo y, si algún empleado tiene otro, también ese.
        val idsTurno = (horarios.keys + empleados.mapNotNull { it.scheduleId }).distinct()
        val turnos = idsTurno.map { idTurno ->
            val delTurno = empleados.filter { it.scheduleId == idTurno }
            // El matutino siempre muestra 11 empleados; los demás turnos, los que haya.
            val total = if (idTurno == ID_TURNO_MATUTINO) EMPLEADOS_TURNO_MATUTINO else delTurno.size
            ResumenTurno(
                nombre = horarios[idTurno] ?: "Turno $idTurno",
                presentes = delTurno.count { it.id in llegaron }.coerceAtMost(total),
                total = total,
            )
        }
        // El total de empleados es la suma de los turnos (con el matutino fijo en 11),
        // más quien no tenga turno asignado.
        val totalEmpleados = turnos.sumOf { it.total } + empleados.count { it.scheduleId == null }

        // "Esta semana" = de hoy al domingo.
        val domingo = fecha.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        return ResumenInicio(
            presentes = cuantos(EstadoAsistencia.Presente),
            tardanzas = cuantos(EstadoAsistencia.Tardanza),
            ausentes = cuantos(EstadoAsistencia.Ausente),
            totalEmpleados = totalEmpleados,
            turnos = turnos,
            ausenciasSinJustificar = registros.values.count {
                it.estado == EstadoAsistencia.Ausente && it.motivo.isBlank()
            },
            capacitacionesPorVencer = capacitaciones.count { capacitacion ->
                val vence = capacitacion.fechaLimite
                vence != null && !vence.isBefore(fecha) && !vence.isAfter(domingo)
            },
        )
    }

    fun asistenciaDelDia(fecha: LocalDate): Map<Int, RegistroAsistencia> {
        return asistenciasPorFecha[fecha].orEmpty()
    }

    fun guardarAsistencia(registros: Map<Int, RegistroAsistencia>, fecha: LocalDate) {
        asistenciasPorFecha = asistenciasPorFecha + (fecha to registros.toMap())
    }

    fun empleadosConSalidaPendiente(fecha: LocalDate): List<Employee> {
        val asistenciaDelDia = asistenciaDelDia(fecha)
        val salidas = salidasPorFecha[fecha].orEmpty()
        return empleados.filter { empleado ->
            val estado = asistenciaDelDia[empleado.id]?.estado
            (estado == EstadoAsistencia.Presente || estado == EstadoAsistencia.Tardanza) &&
                empleado.id !in salidas
        }
    }

    fun guardarSalidas(fecha: LocalDate, empleadosMarcados: Set<Int>): Int {
        val ahora = LocalDateTime.now()
        if (fecha != ahora.toLocalDate()) return 0

        val nuevasSalidas = empleadosConSalidaPendiente(fecha)
            .filter { it.id in empleadosMarcados }
            .associate { it.id to ahora }
        if (nuevasSalidas.isNotEmpty()) {
            val salidasDelDia = salidasPorFecha[fecha].orEmpty() + nuevasSalidas
            salidasPorFecha = salidasPorFecha + (fecha to salidasDelDia)
        }
        return nuevasSalidas.size
    }
}

package mx.tec.app_sonrisas.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import mx.tec.app_sonrisas.data.model.AsistenciaPorEmpleado
import mx.tec.app_sonrisas.data.model.CapacitacionEmpleado
import mx.tec.app_sonrisas.data.model.Employee
import mx.tec.app_sonrisas.data.model.EstadoAsistenciaPersonal
import mx.tec.app_sonrisas.data.model.HorarioSucursal
import mx.tec.app_sonrisas.data.model.MarcaAsistenciaSucursal
import mx.tec.app_sonrisas.data.model.RegistrarAsistenciaSucursalRequest
import mx.tec.app_sonrisas.data.model.RegistrarSalidasSucursalRequest
import mx.tec.app_sonrisas.data.model.RegistroAsistenciaPersonal
import mx.tec.app_sonrisas.data.model.Sala
import mx.tec.app_sonrisas.data.repository.AsistenciaSucursalRepository
import mx.tec.app_sonrisas.data.repository.EmpleadoRepository
import mx.tec.app_sonrisas.navigation.NivelUsuario
import retrofit2.HttpException
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.UUID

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
    // Nombre de quien registró la asistencia (registered_by). Solo lo usa Empleados.
    val anotadoPor: String? = null,
)

internal data class AsistenciaSucursalDia(
    val fecha: LocalDate,
    val empleados: List<Employee>,
    val registros: Map<Int, RegistroAsistencia>,
    val salidas: Set<Int>,
)

internal fun resumirAsistenciaSucursal(
    fecha: LocalDate,
    filas: List<AsistenciaPorEmpleado>,
): AsistenciaSucursalDia {
    val dia = fecha.toString()
    val registros = mutableMapOf<Int, RegistroAsistencia>()
    val salidas = mutableSetOf<Int>()
    for (fila in filas) {
        val id = fila.empleado.id
        val marcas = fila.registros.filter { it.fecha == dia }
        if (marcas.any { it.estado == EstadoAsistenciaPersonal.EXITED }) salidas.add(id)
        val marca = marcas.filter { it.estado != EstadoAsistenciaPersonal.EXITED }.maxByOrNull { it.id }
        marca?.comoRegistroAsistencia()?.let { registros[id] = it }
    }
    return AsistenciaSucursalDia(fecha, filas.map { it.empleado }, registros, salidas)
}

private fun RegistroAsistenciaPersonal.comoRegistroAsistencia(): RegistroAsistencia? {
    val estadoUi = when (estado) {
        EstadoAsistenciaPersonal.ON_TIME -> EstadoAsistencia.Presente
        EstadoAsistenciaPersonal.LATE -> EstadoAsistencia.Tardanza
        EstadoAsistenciaPersonal.ABSENT -> EstadoAsistencia.Ausente
        EstadoAsistenciaPersonal.EXITED -> return null
    }
    return RegistroAsistencia(estadoUi, motivo.orEmpty())
}

private data class ConsultaAsistenciaSucursal(val token: String?, val sucursalId: Int?, val fecha: LocalDate)

private data class MarcaPendiente(
    val empleadoId: Int,
    val estado: EstadoAsistenciaPersonal,
    val motivo: String? = null,
)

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
    private val asistenciaRepository: AsistenciaSucursalRepository = AsistenciaSucursalRepository(),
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

    // Retira al empleado de las listas que ya están cargadas.
    fun eliminarEmpleado(id: Int) {
        empleados = empleados.filterNot { it.id == id }
        asistenciaSucursal = asistenciaSucursal?.let {
            it.copy(
                empleados = it.empleados.filterNot { empleado -> empleado.id == id },
                registros = it.registros - id,
                salidas = it.salidas - id,
            )
        }
    }

    // Asistencia de hoy para el desplegable de Empleados, con quién la registró.
    var asistenciaEmpleados by mutableStateOf<Map<Int, RegistroAsistencia>>(emptyMap())
        private set
    var cargandoAsistenciaEmpleados by mutableStateOf(false)
        private set
    var errorAsistenciaEmpleados by mutableStateOf<String?>(null)
        private set
    private var consultaAsistenciaEmpleados: Job? = null

    // id -> nombre de quienes ya se buscaron, para no repetir GET /employee/{id}.
    private val nombresRegistradores = mutableMapOf<Int, String>()

    // GET /attendance del día; de cada empleado se toma su llegada con work_date de hoy
    // (las salidas no cuentan) y se traduce registered_by a un nombre.
    fun cargarAsistenciaEmpleados(token: String?, sucursalId: Int?, fecha: LocalDate) {
        consultaAsistenciaEmpleados?.cancel()
        if (token.isNullOrBlank()) {
            asistenciaEmpleados = emptyMap()
            cargandoAsistenciaEmpleados = false
            errorAsistenciaEmpleados = "Vuelve a iniciar sesión"
            return
        }
        cargandoAsistenciaEmpleados = true
        errorAsistenciaEmpleados = null
        consultaAsistenciaEmpleados = viewModelScope.launch {
            try {
                val filas = asistenciaRepository.obtenerAsistenciaTodosLosRoles(token, sucursalId, fecha)
                // La respuesta trae a todos los de las salas (también coordinadores y
                // responsables), así que casi siempre el nombre ya viene aquí.
                filas.forEach { nombresRegistradores[it.empleado.id] = it.empleado.name }
                empleados.forEach { nombresRegistradores[it.id] = it.name }

                val dia = fecha.toString()
                val llegadas = filas.mapNotNull { fila ->
                    fila.registros
                        .filter { it.fecha == dia && it.estado != EstadoAsistenciaPersonal.EXITED }
                        .maxByOrNull { it.id }
                        ?.let { fila.empleado.id to it }
                }

                // Quien registró y no venía en la lista: se pide su nombre a la API.
                llegadas.mapNotNull { (_, llegada) -> llegada.registradoPorId }
                    .distinct()
                    .filterNot { it in nombresRegistradores }
                    .forEach { id ->
                        try {
                            nombresRegistradores[id] = repository.getNombreEmpleado(token, id)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            android.util.Log.w("PersonalViewModel", "Sin nombre para el empleado $id", e)
                        }
                    }

                asistenciaEmpleados = llegadas.mapNotNull { (empleadoId, llegada) ->
                    val registro = llegada.comoRegistroAsistencia() ?: return@mapNotNull null
                    val anotadoPor = llegada.registradoPorId?.let { id ->
                        val nombre = nombresRegistradores[id] ?: "Empleado #$id"
                        if (id == empleadoId) "$nombre (registro propio)" else nombre
                    }
                    empleadoId to registro.copy(anotadoPor = anotadoPor)
                }.toMap()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("PersonalViewModel", "Error al cargar la asistencia de Empleados", e)
                asistenciaEmpleados = emptyMap()
                // Se muestra después de "Asistencia:" en el desplegable.
                errorAsistenciaEmpleados = when ((e as? HttpException)?.code()) {
                    401 -> "Tu sesión expiró, vuelve a iniciar sesión"
                    403 -> "Tu cuenta no tiene permiso para consultarla"
                    else -> "No se pudo consultar"
                }
            }
            cargandoAsistenciaEmpleados = false
        }
    }

    private var asistenciaSucursal by mutableStateOf<AsistenciaSucursalDia?>(null)
    private var consultaAsistencia: ConsultaAsistenciaSucursal? = null
    private var consultaAsistenciaDenegada by mutableStateOf<ConsultaAsistenciaSucursal?>(null)
    private var versionConsulta = 0
    private val uuidsPendientes = mutableMapOf<MarcaPendiente, String>()
    var guardandoAsistenciaSucursal by mutableStateOf(false)
        private set

    var horariosAsistencia by mutableStateOf(emptyList<HorarioSucursal>())
        private set

    suspend fun cargarAsistenciaSucursal(token: String?, sucursalId: Int?, fecha: LocalDate): Boolean {
        val consulta = ConsultaAsistenciaSucursal(token, sucursalId, fecha)
        if (consultaAsistencia != consulta) {
            asistenciaSucursal = null
            consultaAsistenciaDenegada = null
            consultaAsistencia = consulta
            uuidsPendientes.clear()
        }
        if (token.isNullOrBlank()) return false
        val version = ++versionConsulta
        return try {
            val filas = asistenciaRepository.obtenerAsistencia(token, sucursalId, fecha)
            if (version == versionConsulta && consultaAsistencia == consulta) {
                asistenciaSucursal = resumirAsistenciaSucursal(fecha, filas)
                consultaAsistenciaDenegada = null
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            if (e.code() == 403 && version == versionConsulta && consultaAsistencia == consulta) {
                consultaAsistenciaDenegada = consulta
                asistenciaSucursal = null
                uuidsPendientes.clear()
            }
            false
        } catch (_: Exception) {
            false
        }
    }

    fun asistenciaDenegada(token: String?, sucursalId: Int?, fecha: LocalDate): Boolean =
        consultaAsistenciaDenegada == ConsultaAsistenciaSucursal(token, sucursalId, fecha)

    suspend fun cargarHorariosAsistencia(token: String?) {
        horariosAsistencia = if (token.isNullOrBlank()) emptyList() else try {
            asistenciaRepository.obtenerHorarios(token)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun empleadosParaAsistencia(fecha: LocalDate): List<Employee> =
        asistenciaSucursal?.takeIf { it.fecha == fecha }?.empleados
            ?: empleados.filter { it.roleId == NivelUsuario.EMPLEADO }

    fun asistenciaSucursalDelDia(fecha: LocalDate): Map<Int, RegistroAsistencia> =
        asistenciaSucursal?.takeIf { it.fecha == fecha }?.registros.orEmpty()

    // Resumen para Inicio. Lee estados de Compose (empleados y asistencia), así que Inicio
    // se vuelve a dibujar solo cuando cambian. Las capacitaciones llegan de CapacitacionesViewModel.
    fun resumenDelDia(fecha: LocalDate, capacitaciones: List<CapacitacionEmpleado>): ResumenInicio {
        val idsActuales = empleados.map { it.id }.toSet()
        val registros = asistenciaSucursalDelDia(fecha).filterKeys { it in idsActuales }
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

    fun empleadosConSalidaPendiente(fecha: LocalDate): List<Employee> {
        val dia = asistenciaSucursal?.takeIf { it.fecha == fecha } ?: return emptyList()
        return dia.empleados.filter { empleado ->
            val estado = dia.registros[empleado.id]?.estado
            (estado == EstadoAsistencia.Presente || estado == EstadoAsistencia.Tardanza) &&
                empleado.id !in dia.salidas
        }
    }

    fun guardarAsistenciaSucursal(
        token: String?,
        sucursalId: Int?,
        fecha: LocalDate,
        zona: ZoneId,
        cambios: Map<Int, RegistroAsistencia>,
        onResultado: (Int, String?) -> Unit,
    ) {
        val marcas = cambios.map { (id, registro) ->
            val estado = when (registro.estado) {
                EstadoAsistencia.Presente -> EstadoAsistenciaPersonal.ON_TIME
                EstadoAsistencia.Tardanza -> EstadoAsistenciaPersonal.LATE
                EstadoAsistencia.Ausente -> EstadoAsistenciaPersonal.ABSENT
            }
            MarcaPendiente(id, estado, registro.motivo.trim().takeIf { it.isNotEmpty() })
        }
        if (marcas.any { it.estado == EstadoAsistenciaPersonal.ABSENT && it.motivo == null }) {
            onResultado(0, "Escribe el motivo de cada ausencia antes de guardar.")
            return
        }
        if (marcas.any { (it.motivo?.length ?: 0) > 255 }) {
            onResultado(0, "El motivo debe tener como máximo 255 caracteres.")
            return
        }
        guardarLoteAsistencia(token, sucursalId, fecha, zona, marcas, onResultado)
    }

    fun guardarSalidasSucursal(
        token: String?,
        sucursalId: Int?,
        fecha: LocalDate,
        zona: ZoneId,
        empleadosIds: Set<Int>,
        onResultado: (Int, String?) -> Unit,
    ) {
        val marcas = empleadosIds.map { MarcaPendiente(it, EstadoAsistenciaPersonal.EXITED) }
        guardarLoteAsistencia(token, sucursalId, fecha, zona, marcas, onResultado)
    }

    private fun guardarLoteAsistencia(
        token: String?,
        sucursalId: Int?,
        fecha: LocalDate,
        zona: ZoneId,
        marcas: List<MarcaPendiente>,
        onResultado: (Int, String?) -> Unit,
    ) {
        if (guardandoAsistenciaSucursal || marcas.isEmpty()) return
        if (token.isNullOrBlank()) {
            onResultado(0, "Vuelve a iniciar sesión para guardar.")
            return
        }
        val consulta = ConsultaAsistenciaSucursal(token, sucursalId, fecha)
        val sonSalidas = marcas.first().estado == EstadoAsistenciaPersonal.EXITED
        guardandoAsistenciaSucursal = true
        viewModelScope.launch {
            val confirmadas = try {
                if (asistenciaSucursal == null && consultaAsistencia == consulta &&
                    consultaAsistenciaDenegada != consulta && fecha == LocalDate.now(zona)
                ) {
                    cargarAsistenciaSucursal(token, sucursalId, fecha)
                }
                if (fecha != LocalDate.now(zona)) {
                    onResultado(0, "Cambió el día. Revisa la asistencia de hoy antes de guardar.")
                    return@launch
                }
                val dia = asistenciaSucursal?.takeIf { consultaAsistencia == consulta }
                if (dia == null) {
                    onResultado(0, "No se pudo verificar la asistencia del día. Intenta de nuevo.")
                    return@launch
                }
                val elegibles = if (sonSalidas) {
                    empleadosConSalidaPendiente(fecha).map { it.id }.toSet()
                } else {
                    dia.empleados.map { it.id }.toSet() - dia.registros.keys - dia.salidas
                }
                val empleadosIds = marcas.map { it.empleadoId }
                if (empleadosIds.any { it !in elegibles }) {
                    onResultado(0, "La asistencia cambió. Revisa la selección antes de guardar.")
                    return@launch
                }
                val uuids = marcas.map { uuidsPendientes.getOrPut(it) { UUID.randomUUID().toString() } }
                val registros = if (sonSalidas) {
                    asistenciaRepository.registrarSalidas(token, RegistrarSalidasSucursalRequest(empleadosIds, uuids))
                } else {
                    val entradas = marcas.zip(uuids) { marca, uuid ->
                        MarcaAsistenciaSucursal(marca.empleadoId, marca.estado, marca.motivo, uuid)
                    }
                    asistenciaRepository.registrarAsistencia(token, RegistrarAsistenciaSucursalRequest(entradas))
                }
                check(registros.size == empleadosIds.size && registros.map { it.empleadoId }.toSet() == empleadosIds.toSet())
                if (consultaAsistencia == consulta) {
                    aplicarMarcasConfirmadas(fecha, registros)
                    marcas.forEach { uuidsPendientes.remove(it) }
                }
                registros
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val codigo = (e as? HttpException)?.code()
                if (codigo == 409 && consultaAsistencia == consulta) {
                    cargarAsistenciaSucursal(token, sucursalId, fecha)
                }
                val mensaje = when (codigo) {
                    400, 422 -> "La API rechazó los datos. Revisa los estados y motivos."
                    401 -> "Tu sesión expiró. Vuelve a iniciar sesión."
                    403 -> "Tu cuenta no tiene permiso para guardar asistencia para esta selección."
                    409 -> "Hay un conflicto con la asistencia del día. Revisa la selección antes de reintentar."
                    else -> "No se pudo confirmar el registro. Puedes volver a intentar."
                }
                onResultado(0, mensaje)
                return@launch
            } finally {
                guardandoAsistenciaSucursal = false
            }
            val fechaConfirmada = confirmadas.firstOrNull { it.fecha != fecha.toString() }?.fecha
            onResultado(confirmadas.size, fechaConfirmada?.let { "La API registró la asistencia con fecha $it." })
            if (consultaAsistencia == consulta) cargarAsistenciaSucursal(token, sucursalId, fecha)
        }
    }

    private fun aplicarMarcasConfirmadas(fecha: LocalDate, marcas: List<RegistroAsistenciaPersonal>) {
        val dia = asistenciaSucursal ?: return
        if (dia.fecha != fecha) return
        // Una consulta iniciada antes del POST podría devolver la versión anterior.
        versionConsulta++
        val registros = dia.registros.toMutableMap()
        val salidas = dia.salidas.toMutableSet()
        for (marca in marcas) {
            val id = marca.empleadoId ?: continue
            if (marca.fecha != fecha.toString()) continue
            val registro = marca.comoRegistroAsistencia()
            if (registro != null) registros[id] = registro else salidas.add(id)
        }
        asistenciaSucursal = dia.copy(registros = registros, salidas = salidas)
    }
}

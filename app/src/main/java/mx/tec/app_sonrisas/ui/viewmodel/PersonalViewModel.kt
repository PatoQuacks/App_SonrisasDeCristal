package mx.tec.app_sonrisas.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mx.tec.app_sonrisas.data.local.AppDatabase
import mx.tec.app_sonrisas.data.local.EmpleadoEntity
import mx.tec.app_sonrisas.data.local.MonitorConexion
import mx.tec.app_sonrisas.data.local.SincronizacionEntity
import mx.tec.app_sonrisas.data.model.Capacitacion
import mx.tec.app_sonrisas.data.model.Employee
import mx.tec.app_sonrisas.data.model.Sala
import mx.tec.app_sonrisas.data.repository.AsistenciaRepository
import mx.tec.app_sonrisas.data.repository.EmpleadoRepository
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter


private const val ID_SUCURSAL_SAN_PEDRO = 1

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

class PersonalViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = EmpleadoRepository()
    private val db = AppDatabase.getInstance(app)
    private val asistenciaRepo = AsistenciaRepository(
        empleadoDao = db.empleadoDao(),
        asistenciaDao = db.asistenciaDao(),
        syncDao = db.sincronizacionDao(),
    )
    private val monitorConexion = MonitorConexion(app)

    val hayInternet: StateFlow<Boolean> = monitorConexion.hayInternet.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = monitorConexion.estaConectado(),
    )

    val pendientesSync: StateFlow<Int> = asistenciaRepo.conteoPendientes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0,
    )

    var resumenSincronizado by mutableStateOf<List<SincronizacionEntity>>(emptyList())
        private set

    val nombresRoles = repository.getNombresRoles()

    var horarios: Map<Int, String> by mutableStateOf(repository.getHorarios())
        private set

    var empleados: List<Employee> by mutableStateOf(repository.getEmpleados())
        private set

    private var empleadosRoom: List<EmpleadoEntity> = emptyList()
    private var ultimoIdEmpleado = empleados.maxOfOrNull { it.id } ?: 0

    var salas: List<Sala> by mutableStateOf(repository.getSalas())
        private set

    val nombresSalas: Map<Int, String>
        get() = salas.associate { it.id to it.nombre }

    var empleadoRecienAgregado by mutableStateOf<String?>(null)
        private set

    val correosRegistrados: Set<String>
        get() = empleados.map { it.email.lowercase() }.toSet()

    var capacitaciones by mutableStateOf(emptyList<Capacitacion>())
        private set

    private var asistenciasPorFecha by mutableStateOf<Map<LocalDate, Map<Int, RegistroAsistencia>>>(
        emptyMap(),
    )

    private var salidasPorFecha by mutableStateOf<Map<LocalDate, Map<Int, LocalDateTime>>>(
        emptyMap(),
    )

    val asistencia: Map<Int, RegistroAsistencia>
        get() = asistenciaDelDia(LocalDate.now())

    var incidencias by mutableStateOf(emptyList<RegistroIncidencia>())
        private set

    init {
        val hoy = LocalDate.now()

        viewModelScope.launch {
            val semilla = repository.getEmpleados().map { it.aEntidad() }
            asistenciaRepo.precargarSiVacio(semilla)
        }

        // Lee empleados desde Room para que la pantalla abra incluso sin señal
        viewModelScope.launch {
            asistenciaRepo.empleados.collect { listaRoom ->
                if (listaRoom.isNotEmpty()) {
                    empleadosRoom = listaRoom
                    empleados = listaRoom.map { it.aModelo() }
                    ultimoIdEmpleado = maxOf(ultimoIdEmpleado, empleados.maxOfOrNull { it.id } ?: 0)
                }
            }
        }

        // Lee asistencias de hoy guardadas en Room
        viewModelScope.launch {
            asistenciaRepo.asistenciaPorFecha(hoy.toString()).collect { registrosRoom ->
                val mapaHoy = registrosRoom.mapNotNull { entidad ->
                    val estado = EstadoAsistencia.entries.find { it.name == entidad.status }
                        ?: return@mapNotNull null
                    entidad.employeeId to RegistroAsistencia(estado, entidad.reason)
                }.toMap()
                asistenciasPorFecha = asistenciasPorFecha + (hoy to mapaHoy)
            }
        }
    }

    fun refrescarDesdeApi(token: String?) {
        if (token.isNullOrBlank()) return
        viewModelScope.launch {
            horarios = asistenciaRepo.refrescarCatalogo(token, nombresRoles, horarios)
        }
    }

    fun sincronizarPendientes(token: String?) {
        if (token.isNullOrBlank() || !hayInternet.value) return
        viewModelScope.launch {
            val enviados = asistenciaRepo.enviarPendientes(token)
            if (enviados.isNotEmpty()) {
                resumenSincronizado = enviados
            }
        }
    }

    fun cerrarResumenSincronizacion() {
        resumenSincronizado = emptyList()
    }

    fun existeSala(nombre: String): Boolean {
        return salas.any { it.nombre.equals(nombre.trim(), ignoreCase = true) }
    }

    fun agregarSala(nombre: String, personalMinimo: Int, coordinador: String) {
        salas = salas + Sala(
            id = (salas.maxOfOrNull { it.id } ?: 0) + 1,
            nombre = nombre.trim(),
            personalMinimo = personalMinimo,
            sucursalId = ID_SUCURSAL_SAN_PEDRO,
            coordinadorEncargado = coordinador,
        )
    }

    fun agregarEmpleado(nuevo: NuevoEmpleado) {
        val empleado = Employee(
            id = ++ultimoIdEmpleado,
            subsidiaryId = ID_SUCURSAL_SAN_PEDRO,
            roomId = nuevo.roomId,
            roleId = nombresRoles.entries.find { it.value == nuevo.ocupacion }?.key,
            roleName = nuevo.ocupacion,
            scheduleId = nuevo.scheduleId,
            name = nuevo.nombre,
            email = nuevo.correo,
        )
        empleados = listOf(empleado) + empleados
        salas = salas.map { sala ->
            if (sala.id == empleado.roomId) sala.copy(empleadosIds = sala.empleadosIds + empleado.id) else sala
        }
        empleadoRecienAgregado = nuevo.nombre
        viewModelScope.launch {
            asistenciaRepo.insertarEmpleado(empleado.aEntidad())
        }
    }

    fun avisoEmpleadoMostrado() {
        empleadoRecienAgregado = null
    }

    fun eliminarEmpleado(id: Int) {
        empleados = empleados.filterNot { it.id == id }
        salas = salas.map { sala ->
            if (id in sala.empleadosIds) sala.copy(empleadosIds = sala.empleadosIds - id) else sala
        }
        asistenciasPorFecha = asistenciasPorFecha.mapValues { (_, registros) -> registros - id }
        salidasPorFecha = salidasPorFecha.mapValues { (_, salidas) -> salidas - id }
        capacitaciones = capacitaciones.map { it.copy(empleadosAsignados = it.empleadosAsignados - id) }
        viewModelScope.launch {
            asistenciaRepo.eliminarEmpleado(id)
        }
    }

    fun agregarCapacitacion(nombre: String, fechaVencimiento: LocalDate) {
        val empleadosAsignados = empleados
            .filter { it.subsidiaryId == ID_SUCURSAL_SAN_PEDRO }
            .map { it.id }
            .toSet()
        capacitaciones = listOf(Capacitacion(nombre.trim(), fechaVencimiento, empleadosAsignados)) +
                capacitaciones
    }

    fun guardarIncidencias(registros: List<RegistroIncidencia>) {
        incidencias = registros.toList()
    }

    fun asistenciaDelDia(fecha: LocalDate): Map<Int, RegistroAsistencia> {
        return asistenciasPorFecha[fecha].orEmpty()
    }

    // Siempre guarda en Room; si hay internet intenta enviar inmediatamente
    fun guardarAsistencia(
        registros: Map<Int, RegistroAsistencia>,
        fecha: LocalDate,
        token: String? = null,
    ) {
        asistenciasPorFecha = asistenciasPorFecha + (fecha to registros.toMap())

        viewModelScope.launch {
            val mapaEmpleados = empleadosRoom.associateBy { it.id }
            for ((empleadoId, registro) in registros) {
                val empleadoEntity = mapaEmpleados[empleadoId]
                    ?: empleados.find { it.id == empleadoId }?.aEntidad()
                    ?: continue

                asistenciaRepo.guardarAsistenciaLocal(
                    empleado = empleadoEntity,
                    workDate = fecha.toString(),
                    status = registro.estado.name,
                    reason = registro.motivo,
                )
            }

            if (hayInternet.value && !token.isNullOrBlank()) {
                val enviados = asistenciaRepo.enviarPendientes(token)
                if (enviados.isNotEmpty()) {
                    resumenSincronizado = enviados
                }
            }
        }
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

            val salidaIso = OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
            viewModelScope.launch {
                for (empleadoId in nuevasSalidas.keys) {
                    asistenciaRepo.guardarSalidaLocal(empleadoId, fecha.toString(), salidaIso)
                }
            }
        }
        return nuevasSalidas.size
    }

    private fun Employee.aEntidad(): EmpleadoEntity {
        val rol = roleName ?: nombresRoles[roleId] ?: "Sin rol"
        return EmpleadoEntity(
            id = id,
            name = name,
            email = email,
            subsidiaryId = subsidiaryId,
            roomId = roomId,
            roleId = roleId,
            roleName = rol,
            personnelTypeId = personnelTypeId,
            labor = rol,
            scheduleId = scheduleId,
            horario = horarios[scheduleId] ?: "Sin horario",
        )
    }

    private fun EmpleadoEntity.aModelo(): Employee = Employee(
        id = id,
        subsidiaryId = subsidiaryId,
        roomId = roomId,
        roleId = roleId,
        scheduleId = scheduleId,
        name = name,
        email = email,
        roleName = roleName,
        personnelTypeId = personnelTypeId,
    )
}
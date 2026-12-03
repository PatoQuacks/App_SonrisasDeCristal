package mx.tec.app_sonrisas.ui.screens.inferior

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mx.tec.app_sonrisas.ui.components.EncabezadoPantalla
import mx.tec.app_sonrisas.data.model.Employee
import mx.tec.app_sonrisas.data.model.HorarioSucursal
import mx.tec.app_sonrisas.data.model.puesto
import mx.tec.app_sonrisas.ui.viewmodel.EstadoAsistencia
import mx.tec.app_sonrisas.ui.viewmodel.RegistroAsistencia
import java.time.LocalDateTime

private val coloresAsistencia = listOf(Color(0xFF0C9E53), Color(0xFFE5A000), Color(0xFFC4110D))
private val anchoColumna = 48.dp
private const val TODOS_LOS_TURNOS = 0
private const val TURNO_ACTUAL = -1

@Composable
fun AsistenciaScreen(
    empleados: List<Employee>,
    horarios: List<HorarioSucursal>,
    ahora: LocalDateTime,
    nombresRoles: Map<Int, String>,
    asistenciaGuardada: Map<Int, RegistroAsistencia>,
    guardando: Boolean,
    onCancelar: () -> Unit,
    onGuardar: (Map<Int, RegistroAsistencia>, continuarASalidas: Boolean, onConfirmado: () -> Unit) -> Unit,
    onAbrirSalidas: () -> Unit,
) {
    val fecha = ahora.toLocalDate()
    var cambios by remember(fecha) { mutableStateOf(emptyMap<Int, RegistroAsistencia>()) }
    var confirmarSalidas by remember(fecha) { mutableStateOf(false) }
    var turnoSeleccionado by rememberSaveable { mutableStateOf(TODOS_LOS_TURNOS) }
    val horarioSeleccionado = horarios.firstOrNull { it.id == turnoSeleccionado }
    val horariosActivos = if (turnoSeleccionado == TURNO_ACTUAL) {
        horarios.filter { it.estaActivo(ahora) }.map { it.id }.toSet()
    } else {
        emptySet()
    }
    val empleadosVisibles = when {
        horarioSeleccionado != null -> empleados.filter { it.scheduleId == horarioSeleccionado.id }
        horariosActivos.isNotEmpty() -> empleados.filter { it.scheduleId in horariosActivos }
        else -> empleados
    }
    val colores = MaterialTheme.colorScheme
    val idsDisponibles = empleados.map { it.id }.toSet() - asistenciaGuardada.keys
    val pendientes = cambios.filterKeys { it in idsDisponibles }

    LaunchedEffect(idsDisponibles) {
        cambios = cambios.filterKeys { it in idsDisponibles }
    }
    BackHandler(enabled = guardando) {}

    fun cambiarRegistro(id: Int, registro: RegistroAsistencia?) {
        if (guardando || id !in idsDisponibles) return
        cambios = if (registro == null) cambios - id else cambios + (id to registro)
    }

    if (confirmarSalidas) {
        AlertDialog(
            onDismissRequest = { confirmarSalidas = false },
            title = { Text("Cambios pendientes") },
            text = { Text("Guarda la asistencia para actualizar la lista de salidas.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarSalidas = false
                        if (pendientes.isEmpty()) onAbrirSalidas()
                        else onGuardar(pendientes, true) { cambios = emptyMap() }
                    },
                    enabled = !guardando,
                ) {
                    Text("Guardar y continuar")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarSalidas = false }) {
                    Text("Volver a asistencia")
                }
            },
        )
    }

    Column(Modifier.fillMaxSize().background(colores.surface)) {
        EncabezadoPantalla {
            Button(
                onClick = onCancelar,
                enabled = !guardando,
                modifier = Modifier.weight(0.43f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colores.onPrimaryContainer,
                    contentColor = colores.primaryContainer,
                ),
            ) {
                Text("Cancelar")
            }
            Button(
                onClick = { onGuardar(pendientes, false) { cambios = emptyMap() } },
                enabled = !guardando && pendientes.isNotEmpty(),
                modifier = Modifier.weight(0.57f),
            ) {
                Text(if (guardando) "Guardando…" else "Guardar Cambios")
            }
        }

        AccionesAsistencia(
            puedeMarcar = !guardando && empleadosVisibles.any { it.id in idsDisponibles },
            puedeAbrirSalidas = !guardando,
            onMarcarTodos = {
                val presente = RegistroAsistencia(EstadoAsistencia.Presente)
                empleadosVisibles.forEach { cambiarRegistro(it.id, presente) }
            },
            onRegistrarSalidas = {
                if (pendientes.isEmpty()) onAbrirSalidas()
                else confirmarSalidas = true
            },
        )

        val etiquetaTurno = when {
            horarioSeleccionado != null -> horarioSeleccionado.nombre
            horariosActivos.isNotEmpty() -> "Turno actual"
            turnoSeleccionado == TURNO_ACTUAL && horarios.isNotEmpty() -> "Todos los turnos · sin turno activo"
            else -> "Todos los turnos"
        }
        SelectorTurnoAsistencia(etiquetaTurno, horarios) { turnoSeleccionado = it }

        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text("Empleado", fontWeight = FontWeight.Medium)
            }
            EstadoAsistencia.entries.forEachIndexed { indice, estado ->
                Box(Modifier.width(anchoColumna), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.size(32.dp).background(coloresAsistencia[indice]),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = estado.letra,
                            color = if (estado == EstadoAsistencia.Tardanza) Color.Black else Color.White,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.semantics { contentDescription = estado.etiqueta },
                        )
                    }
                }
            }
        }

        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            items(empleadosVisibles, key = { it.id }) { empleado ->
                val empleadoId = empleado.id
                val registro = asistenciaGuardada[empleadoId] ?: pendientes[empleadoId]
                val puedeEditar = !guardando && empleadoId in idsDisponibles
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 66.dp)
                        .padding(start = 12.dp, end = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${empleado.name}\n(${empleado.puesto(nombresRoles)})",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    EstadoAsistencia.entries.forEach { estado ->
                        val seleccionado = registro?.estado == estado
                        Box(Modifier.width(anchoColumna), contentAlignment = Alignment.Center) {
                            Checkbox(
                                checked = seleccionado,
                                enabled = puedeEditar,
                                onCheckedChange = { marcar ->
                                    cambiarRegistro(empleadoId, if (marcar) RegistroAsistencia(estado) else null)
                                },
                                modifier = Modifier.semantics {
                                    contentDescription = "${estado.etiqueta}, empleado $empleadoId"
                                },
                            )
                        }
                    }
                }

                if (registro != null && registro.estado != EstadoAsistencia.Presente) {
                    Row(
                        modifier = Modifier.fillMaxWidth().background(colores.surfaceVariant)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.width(80.dp), contentAlignment = Alignment.Center) {
                            Text("Motivo", fontWeight = FontWeight.Medium)
                        }
                        OutlinedTextField(
                            value = registro.motivo,
                            readOnly = !puedeEditar,
                            onValueChange = { motivo ->
                                cambiarRegistro(empleadoId, registro.copy(motivo = motivo))
                            },
                            modifier = Modifier.weight(1f).semantics {
                                contentDescription = "Motivo, empleado $empleadoId"
                            },
                            shape = RectangleShape,
                            maxLines = 3,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colores.surface,
                                unfocusedContainerColor = colores.surface,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectorTurnoAsistencia(
    etiqueta: String,
    horarios: List<HorarioSucursal>,
    onSeleccionar: (Int) -> Unit,
) {
    var abierto by remember { mutableStateOf(false) }
    Box(Modifier.padding(horizontal = 12.dp)) {
        TextButton(onClick = { abierto = true }) {
            Text(etiqueta)
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            DropdownMenuItem(
                text = { Text("Todos los turnos") },
                onClick = {
                    onSeleccionar(TODOS_LOS_TURNOS)
                    abierto = false
                },
            )
            DropdownMenuItem(
                text = { Text("Turno actual") },
                enabled = horarios.isNotEmpty(),
                onClick = {
                    onSeleccionar(TURNO_ACTUAL)
                    abierto = false
                },
            )
            horarios.forEach { horario ->
                DropdownMenuItem(
                    text = { Text(horario.nombre) },
                    onClick = {
                        onSeleccionar(horario.id)
                        abierto = false
                    },
                )
            }
        }
    }
}

@Composable
private fun AccionesAsistencia(
    puedeMarcar: Boolean,
    puedeAbrirSalidas: Boolean,
    onMarcarTodos: () -> Unit,
    onRegistrarSalidas: () -> Unit,
) {
    val todosPresentes: @Composable (Modifier) -> Unit = { modifier ->
        Button(
            onClick = onMarcarTodos,
            enabled = puedeMarcar,
            modifier = modifier.heightIn(min = 48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF278287),
                contentColor = Color.White,
            ),
        ) {
            Text("Todos presentes")
        }
    }
    val registrarSalidas: @Composable (Modifier) -> Unit = { modifier ->
        OutlinedButton(
            onClick = onRegistrarSalidas,
            enabled = puedeAbrirSalidas,
            modifier = modifier.heightIn(min = 48.dp),
        ) {
            Text("Registrar salidas")
        }
    }

    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
        if (maxWidth >= 336.dp && LocalDensity.current.fontScale <= 1.15f) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                todosPresentes(Modifier.weight(1f))
                registrarSalidas(Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                todosPresentes(Modifier.fillMaxWidth())
                registrarSalidas(Modifier.fillMaxWidth())
            }
        }
    }
}

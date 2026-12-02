package mx.tec.app_sonrisas.ui.screens.inferior

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import mx.tec.app_sonrisas.data.model.TipoIncidencia
import mx.tec.app_sonrisas.ui.components.SelectorFecha
import mx.tec.app_sonrisas.ui.viewmodel.FormularioIncidenciaUiState
import java.time.LocalDate

@Composable
fun AgregarIncidenciaScreen(
    estado: FormularioIncidenciaUiState,
    guardando: Boolean,
    guardadoLocalPendiente: Boolean,
    errorGuardar: String?,
    onReintentar: () -> Unit,
    onReintentarGuardadoLocal: () -> Unit,
    onCancelar: () -> Unit,
    onGuardar: (Int, List<Int>, String, LocalDate) -> Unit,
) {
    var tipoId by rememberSaveable { mutableStateOf<Int?>(null) }
    var empleadosIds by rememberSaveable { mutableStateOf(intArrayOf()) }
    var busqueda by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var diaIncidente by rememberSaveable { mutableStateOf<Long?>(null) }
    var mostrarValidacion by rememberSaveable { mutableStateOf(false) }

    val fecha = diaIncidente?.let(LocalDate::ofEpochDay)
    val lista = rememberLazyListState()
    val alcance = rememberCoroutineScope()
    val opciones = estado as? FormularioIncidenciaUiState.Disponible
    val tipo = opciones?.tipos?.firstOrNull { it.id == tipoId }
    val idsSeleccionados = opciones?.empleados.orEmpty()
        .filter { it.id in empleadosIds }
        .map { it.id }
    val colores = MaterialTheme.colorScheme

    BackHandler(enabled = guardando) {}

    if (guardadoLocalPendiente) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        ) {
            Text(errorGuardar ?: "Guardando la descripción y la fecha en el dispositivo.")
            Button(onClick = onReintentarGuardadoLocal, enabled = !guardando) {
                Text(if (guardando) "Guardando…" else "Reintentar guardado local")
            }
            TextButton(onClick = onCancelar, enabled = !guardando) {
                Text("Volver al historial")
            }
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (estado) {
            FormularioIncidenciaUiState.Cargando -> Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            is FormularioIncidenciaUiState.Error -> Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(estado.mensaje, color = colores.error)
                TextButton(onClick = onReintentar) { Text("Reintentar") }
            }

            is FormularioIncidenciaUiState.Disponible -> {
                val empleadosVisibles = remember(estado.empleados, busqueda) {
                    estado.empleados.filter { it.name.contains(busqueda.trim(), ignoreCase = true) }
                }
                val nombresRepetidos = remember(estado.empleados) {
                    estado.empleados.groupingBy { it.name }.eachCount().filterValues { it > 1 }.keys
                }
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = lista) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SelectorTipoIncidencia(
                                tipos = estado.tipos,
                                tipo = tipo,
                                habilitado = !guardando,
                                onSeleccionar = { tipoId = it.id },
                            )
                            if (estado.tipos.isEmpty()) {
                                Text("No hay tipos de incidencia disponibles.")
                            } else if (mostrarValidacion && tipo == null) {
                                Text("Selecciona un tipo de incidencia.", color = colores.error)
                            }
                            val errorDescripcion = mostrarValidacion && descripcion.isBlank()
                            OutlinedTextField(
                                value = descripcion,
                                onValueChange = { descripcion = it },
                                label = { Text("Descripción") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 3,
                                maxLines = 5,
                                enabled = !guardando,
                                isError = errorDescripcion,
                                supportingText = {
                                    Text(
                                        if (errorDescripcion) "Escribe la descripción del incidente."
                                        else "La descripción y la fecha se guardan en este dispositivo.",
                                    )
                                },
                            )
                            SelectorFecha(
                                etiqueta = "Fecha del incidente",
                                fecha = fecha,
                                habilitado = !guardando,
                                onSeleccionar = { diaIncidente = it.toEpochDay() },
                                error = if (mostrarValidacion && fecha == null) {
                                    "Selecciona la fecha del incidente."
                                } else null,
                            )
                            Text("Personal involucrado", style = MaterialTheme.typography.titleSmall)
                            if (estado.empleados.isNotEmpty()) {
                                OutlinedTextField(
                                    value = busqueda,
                                    onValueChange = { busqueda = it },
                                    label = { Text("Buscar por nombre") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    enabled = !guardando,
                                )
                                Text(
                                    "Personas seleccionadas: ${idsSeleccionados.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                if (mostrarValidacion && idsSeleccionados.isEmpty()) {
                                    Text("Selecciona al menos un empleado.", color = colores.error)
                                }
                            }
                        }
                    }
                    if (empleadosVisibles.isEmpty()) {
                        item {
                            Text(
                                if (estado.empleados.isEmpty()) "No hay empleados disponibles."
                                else "No se encontraron empleados con ese nombre.",
                            )
                        }
                    }
                    items(empleadosVisibles, key = { it.id }) { empleado ->
                        val seleccionado = empleado.id in empleadosIds
                        Row(
                            modifier = Modifier.fillMaxWidth().toggleable(
                                value = seleccionado,
                                enabled = !guardando,
                                role = Role.Checkbox,
                                onValueChange = { marcar ->
                                    empleadosIds = if (marcar) {
                                        empleadosIds + empleado.id
                                    } else {
                                        empleadosIds.filterNot { it == empleado.id }.toIntArray()
                                    }
                                },
                            ).padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = seleccionado, onCheckedChange = null, enabled = !guardando)
                            Column {
                                Text(empleado.name)
                                if (empleado.name in nombresRepetidos) {
                                    Text(
                                        empleado.email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colores.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (errorGuardar != null) Text(errorGuardar, color = colores.error)
        if (tipoId != null || empleadosIds.isNotEmpty() || descripcion.isNotBlank() || fecha != null) {
            TextButton(onClick = onCancelar, enabled = !guardando) {
                Text("Eliminar Incidente", color = colores.error)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onCancelar, enabled = !guardando, modifier = Modifier.weight(1f)) {
                Text("Cancelar")
            }
            Button(
                onClick = {
                    mostrarValidacion = true
                    if (tipo != null && idsSeleccionados.isNotEmpty() && descripcion.isNotBlank() && fecha != null) {
                        onGuardar(tipo.id, idsSeleccionados, descripcion, fecha)
                    } else {
                        alcance.launch { lista.animateScrollToItem(0) }
                    }
                },
                enabled = !guardando && opciones != null &&
                    opciones.tipos.isNotEmpty() && opciones.empleados.isNotEmpty(),
                modifier = Modifier.weight(1f),
            ) {
                Text(if (guardando) "Guardando…" else "Guardar Cambios")
            }
        }
    }
}

@Composable
private fun SelectorTipoIncidencia(
    tipos: List<TipoIncidencia>,
    tipo: TipoIncidencia?,
    habilitado: Boolean,
    onSeleccionar: (TipoIncidencia) -> Unit,
) {
    var expandido by remember { mutableStateOf(false) }
    Column {
        Text("Tipo de incidencia", style = MaterialTheme.typography.titleSmall)
        Box {
            OutlinedButton(
                onClick = { expandido = true },
                enabled = habilitado && tipos.isNotEmpty(),
            ) {
                Text(tipo?.nombre ?: "Seleccionar tipo")
            }
            DropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
                tipos.forEach { opcion ->
                    DropdownMenuItem(
                        text = { Text(opcion.nombre) },
                        onClick = {
                            onSeleccionar(opcion)
                            expandido = false
                        },
                    )
                }
            }
        }
    }
}

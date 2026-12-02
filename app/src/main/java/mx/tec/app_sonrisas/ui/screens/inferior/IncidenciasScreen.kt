package mx.tec.app_sonrisas.ui.screens.inferior

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import mx.tec.app_sonrisas.data.model.IncidenciaApi
import mx.tec.app_sonrisas.data.repository.DetalleIncidenciaLocal
import mx.tec.app_sonrisas.ui.viewmodel.IncidenciasUiState
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

private val formatoFechaIncidente =
    DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.forLanguageTag("es-MX"))
private val formatoFechaLocal =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-MX"))

@Composable
fun IncidenciasScreen(
    estado: IncidenciasUiState,
    zonaSucursal: ZoneId?,
    onReintentar: () -> Unit,
    onAgregar: (() -> Unit)? = null,
) {
    Column(Modifier.fillMaxSize()) {
        if (onAgregar != null) {
            Button(
                onClick = onAgregar,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text("+ Agregar Nuevo Incidente")
            }
        }
        if (estado is IncidenciasUiState.Disponible && estado.errorLecturaLocal) {
            Text(
                "No se pudieron leer la descripción y la fecha guardadas en este dispositivo.",
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.error,
            )
            TextButton(onClick = onReintentar, modifier = Modifier.padding(horizontal = 8.dp)) {
                Text("Reintentar")
            }
        }
        ContenidoIncidencias(estado, zonaSucursal, onReintentar)
    }
}

@Composable
private fun ContenidoIncidencias(
    estado: IncidenciasUiState,
    zonaSucursal: ZoneId?,
    onReintentar: () -> Unit,
) {
    when (estado) {
        IncidenciasUiState.Cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        is IncidenciasUiState.Error -> Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(estado.mensaje)
            TextButton(onClick = onReintentar) { Text("Reintentar") }
        }

        is IncidenciasUiState.Disponible -> {
            val historial = estado.historial
            if (historial.incidencias.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    Text(
                        if (historial.total == 0) "Todavía no hay incidencias registradas."
                        else "No hay incidencias en esta respuesta.",
                    )
                }
            } else {
                HistorialIncidencias(
                    historial.incidencias, historial.total, zonaSucursal, estado.detallesLocales,
                )
            }
        }
    }
}

@Composable
private fun HistorialIncidencias(
    incidencias: List<IncidenciaApi>,
    total: Int,
    zonaSucursal: ZoneId?,
    detallesLocales: Map<Int, DetalleIncidenciaLocal>,
) {
    var seleccionadaId by rememberSaveable { mutableStateOf<Int?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(incidencias, key = { it.id }) { incidencia ->
            val detalle = detallesLocales[incidencia.id]
            OutlinedCard(
                onClick = { seleccionadaId = incidencia.id },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = incidencia.tipo ?: "Incidencia #${incidencia.id}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = detalle?.fecha?.format(formatoFechaLocal)
                            ?: formatearFechaIncidente(incidencia.fechaIncidente, zonaSucursal)
                            ?: "Fecha de incidencia sin registrar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    (detalle?.descripcion ?: incidencia.descripcion)?.takeIf { it.isNotBlank() }?.let {
                        Text(it, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        text = incidencia.nombresEmpleados.joinToString(", ")
                            .ifBlank { "Sin empleados registrados" },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        if (total > incidencias.size) {
            item {
                Text(
                    "Mostrando ${incidencias.size} de $total incidencias.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }

    incidencias.firstOrNull { it.id == seleccionadaId }?.let { incidencia ->
        val detalle = detallesLocales[incidencia.id]
        AlertDialog(
            onDismissRequest = { seleccionadaId = null },
            title = { Text(incidencia.tipo ?: "Incidencia #${incidencia.id}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    (detalle?.descripcion ?: incidencia.descripcion)?.takeIf { it.isNotBlank() }
                        ?.let { Text(it) }
                    val fecha = detalle?.fecha?.format(formatoFechaLocal)
                        ?: formatearFechaIncidente(incidencia.fechaIncidente, zonaSucursal)
                    fecha?.let { Text("Ocurrió el $it") }
                    val empleados = incidencia.nombresEmpleados.joinToString(", ")
                    Text(if (empleados.isBlank()) "Sin empleados registrados" else "Personal involucrado: $empleados")
                    incidencia.registradoPor?.let { Text("Registró la incidencia: $it") }
                    formatearFechaIncidente(incidencia.fechaRegistro, zonaSucursal)?.let {
                        Text("Registro del $it")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { seleccionadaId = null }) { Text("Cerrar") }
            },
        )
    }
}

private fun formatearFechaIncidente(valor: String?, zonaSucursal: ZoneId?): String? {
    if (valor == null) return null

    return try {
        val fecha = OffsetDateTime.parse(valor)
        if (zonaSucursal == null) {
            fecha.format(formatoFechaIncidente)
        } else {
            fecha.atZoneSameInstant(zonaSucursal).format(formatoFechaIncidente)
        }
    } catch (_: DateTimeParseException) {
        null
    }
}

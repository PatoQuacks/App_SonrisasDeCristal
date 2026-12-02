package mx.tec.app_sonrisas.ui.screens.lateral

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mx.tec.app_sonrisas.data.model.CapacitacionEmpleado
import java.time.format.DateTimeFormatter

private val formatoFechaCapacitacion = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@Composable
fun CapacitacionesScreen(
    sucursal: String?,
    capacitaciones: List<CapacitacionEmpleado>,
    cargando: Boolean,
    error: String?,
    onReintentar: () -> Unit,
    onAgregar: (() -> Unit)?,
) {
    var seleccion by rememberSaveable { mutableStateOf<Int?>(null) }
    val colores = MaterialTheme.colorScheme

    Column(
        Modifier.fillMaxSize().background(colores.surface)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        if (!sucursal.isNullOrBlank()) {
            Text(sucursal, style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant)
        }
        if (onAgregar != null) {
            Button(
                onClick = onAgregar,
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            ) {
                Text("+ Agregar capacitación")
            }
        }
        if (cargando) {
            CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).padding(12.dp))
        }
        if (error != null) {
            Text(error, color = colores.error)
            TextButton(onClick = onReintentar) { Text("Reintentar") }
        }
        if (!cargando && error == null && capacitaciones.isEmpty()) {
            Text("Todavía no hay capacitaciones en esta sucursal.")
        }

        LazyColumn(Modifier.weight(1f)) {
            items(capacitaciones, key = { it.id }) { capacitacion ->
                FilaCapacitacion(capacitacion, onVer = { seleccion = capacitacion.id })
                HorizontalDivider()
            }
        }
    }

    capacitaciones.firstOrNull { it.id == seleccion }?.let { capacitacion ->
        AlertDialog(
            onDismissRequest = { seleccion = null },
            title = { Text(capacitacion.nombre) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(capacitacion.descripcion)
                    FechasCapacitacion(capacitacion)
                }
            },
            confirmButton = {
                TextButton(onClick = { seleccion = null }) { Text("Cerrar") }
            },
        )
    }
}

@Composable
private fun FilaCapacitacion(capacitacion: CapacitacionEmpleado, onVer: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .clickable(onClickLabel = "Ver detalle", onClick = onVer)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = capacitacion.nombre,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            FechasCapacitacion(capacitacion)
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
private fun FechasCapacitacion(capacitacion: CapacitacionEmpleado) {
    val estilo = MaterialTheme.typography.bodyMedium
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    capacitacion.fechaInicio?.let {
        Text("Inicio: ${it.format(formatoFechaCapacitacion)}", style = estilo, color = color)
    }
    capacitacion.fechaLimite?.let {
        Text("Vence el ${it.format(formatoFechaCapacitacion)}", style = estilo, color = color)
    }
}

package mx.tec.app_sonrisas.ui.screens.empleado

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.tec.app_sonrisas.data.model.CapacitacionEmpleado
import mx.tec.app_sonrisas.ui.viewmodel.CapacitacionesEmpleadoUiState
import mx.tec.app_sonrisas.ui.viewmodel.CapacitacionesEmpleadoViewModel
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatoFecha =
    DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-MX"))

@Composable
fun CapacitacionesEmpleado(
    token: String?,
    viewModel: CapacitacionesEmpleadoViewModel = viewModel(),
) {
    LaunchedEffect(token) {
        viewModel.cargar(token)
    }

    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center,
    ) {
        when (val estado = viewModel.estado) {
            CapacitacionesEmpleadoUiState.Cargando -> CircularProgressIndicator()
            is CapacitacionesEmpleadoUiState.Error -> {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(estado.mensaje, textAlign = TextAlign.Center)
                    TextButton(onClick = { viewModel.cargar(token) }) { Text("Reintentar") }
                }
            }
            is CapacitacionesEmpleadoUiState.Disponible -> {
                if (estado.capacitaciones.isEmpty()) {
                    Text("Aún no hay capacitaciones para mostrar.", modifier = Modifier.padding(24.dp))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(estado.capacitaciones, key = { it.id }) { capacitacion ->
                            TarjetaCapacitacion(capacitacion)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaCapacitacion(capacitacion: CapacitacionEmpleado) {
    val colores = MaterialTheme.colorScheme
    val tipos = MaterialTheme.typography
    val fechaInicio = capacitacion.fechaInicio?.format(formatoFecha)
    val fechaLimite = capacitacion.fechaLimite?.format(formatoFecha)

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, colores.outlineVariant),
        colors = CardDefaults.outlinedCardColors(containerColor = colores.surface),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(capacitacion.nombre, style = tipos.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(capacitacion.descripcion, style = tipos.bodyMedium)
            Text(
                fechaInicio?.let { "Inicia el $it" } ?: "Sin fecha de inicio",
                style = tipos.bodyMedium,
                color = colores.onSurfaceVariant,
            )
            Text(
                fechaLimite?.let { "Vence el $it" } ?: "Sin fecha límite",
                style = tipos.bodyMedium,
                color = colores.onSurfaceVariant,
            )
        }
    }
}

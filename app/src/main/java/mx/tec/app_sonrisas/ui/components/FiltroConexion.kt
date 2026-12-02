package mx.tec.app_sonrisas.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import mx.tec.app_sonrisas.data.local.SincronizacionEntity

@Composable
fun RequiereInternet(
    hayInternet: Boolean,
    contenido: @Composable () -> Unit,
) {
    if (hayInternet) {
        contenido()
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Sin conexión a Internet",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Esta pantalla no funciona sin Internet. Solo la toma de asistencia del responsable está disponible sin conexión.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun DialogoResumenSincronizacion(
    registros: List<SincronizacionEntity>,
    onCerrar: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Sincronización completada (${registros.size})") },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(registros, key = { it.id }) { item ->
                    Column(Modifier.fillMaxWidth()) {
                        Text(
                            text = "${item.nombreEmpleado} (ID ${item.employeeId})",
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Rol: ${item.rolEtiqueta} · Labor: ${item.labor}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            text = "Horario: ${item.horario}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            text = "Fecha: ${item.workDate} · Estado: ${item.status}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        if (item.reason.isNotBlank()) {
                            Text(
                                text = "Motivo: ${item.reason}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Text(
                            text = "Registro: ${item.occurredAt} · Salida: ${item.exitOccurredAt ?: "--"}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        HorizontalDivider(Modifier.padding(top = 6.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCerrar) { Text("Aceptar") }
        },
    )
}
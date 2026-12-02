package mx.tec.app_sonrisas.ui.screens.lateral

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import mx.tec.app_sonrisas.data.model.Sala
import mx.tec.app_sonrisas.navigation.Pantalla
import mx.tec.app_sonrisas.ui.components.EncabezadoPantalla

@Composable
fun SalasScreen(
    salas: List<Sala>,
    cargando: Boolean,
    error: String?,
    puedeAgregar: Boolean,
    onReintentar: () -> Unit,
    plantel: String = "",
) {
    val resumen = if (salas.size == 1) "1 sala registrada" else "${salas.size} salas registradas"
    val encabezado = when {
        salas.isNotEmpty() || (!cargando && error == null) ->
            if (plantel.isBlank()) resumen else "$plantel · $resumen"
        else -> plantel.ifBlank { "Salas de la sucursal" }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        EncabezadoPantalla(texto = encabezado)

        if (error != null) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Text(error, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onReintentar) { Text("Reintentar") }
            }
        }
        if (cargando && salas.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (salas.isEmpty() && error == null) {
            SinSalas(puedeAgregar)
        } else if (salas.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                // Espacio al final para que el botón flotante no tape la última sala.
                contentPadding = PaddingValues(bottom = 88.dp),
            ) {
                items(salas, key = { it.id }) { sala ->
                    SalaItem(sala)
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }
}

@Composable
private fun SinSalas(puedeAgregar: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Pantalla.Salas.icono,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Aún no hay salas registradas",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        if (puedeAgregar) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Toca \"Agregar sala\" para crear la primera.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SalaItem(sala: Sala) {
    val colorTexto = MaterialTheme.colorScheme.onPrimaryContainer
    val faltantes = sala.faltantes

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = sala.nombre,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colorTexto,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "ID ${sala.id}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = "Personal asignado: ${sala.personalAsignado ?: "—"} · Mínimo requerido: ${sala.personalMinimo}",
            style = MaterialTheme.typography.bodyMedium,
            color = colorTexto,
        )
        if (faltantes != null) {
            Text(
                text = if (faltantes > 0) "Faltan $faltantes para cubrir el mínimo" else "Personal mínimo cubierto",
                style = MaterialTheme.typography.bodySmall,
                color = if (faltantes > 0) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.secondary
                },
            )
        }
    }
}

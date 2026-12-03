package mx.tec.app_sonrisas.ui.screens.inferior

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mx.tec.app_sonrisas.data.model.Employee
import mx.tec.app_sonrisas.data.model.puesto
import mx.tec.app_sonrisas.ui.components.EncabezadoPantalla
import java.time.LocalDate

@Composable
fun SalidasScreen(
    fecha: LocalDate,
    empleados: List<Employee>,
    nombresRoles: Map<Int, String>,
    guardando: Boolean,
    onCancelar: () -> Unit,
    onGuardar: (Set<Int>, onConfirmado: () -> Unit) -> Unit,
) {
    var marcados by remember(fecha) { mutableStateOf(emptySet<Int>()) }
    val idsDisponibles = empleados.map { it.id }.toSet()
    val seleccion = marcados intersect idsDisponibles
    val colores = MaterialTheme.colorScheme

    LaunchedEffect(idsDisponibles) { marcados = marcados intersect idsDisponibles }
    BackHandler(enabled = guardando) {}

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
                onClick = { onGuardar(seleccion) { marcados = emptySet() } },
                enabled = !guardando && seleccion.isNotEmpty(),
                modifier = Modifier.weight(0.57f),
            ) {
                Text(if (guardando) "Guardando…" else "Guardar Cambios")
            }
        }

        Button(
            onClick = { marcados = empleados.map { it.id }.toSet() },
            enabled = !guardando && empleados.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF278287),
                contentColor = Color.White,
            ),
        ) {
            Text("Marcar todas las salidas")
        }

        if (empleados.isEmpty()) {
            Text(
                text = "No hay salidas pendientes",
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
        } else {
            LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                items(empleados, key = { it.id }) { empleado ->
                    val nombre = "${empleado.name} (#${empleado.id})"
                    val rol = empleado.puesto(nombresRoles)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "$nombre\n($rol)",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Checkbox(
                            checked = empleado.id in seleccion,
                            enabled = !guardando,
                            onCheckedChange = { marcar ->
                                marcados = if (marcar) marcados + empleado.id else marcados - empleado.id
                            },
                            modifier = Modifier.semantics {
                                contentDescription = "Marcar salida de $nombre"
                            },
                        )
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

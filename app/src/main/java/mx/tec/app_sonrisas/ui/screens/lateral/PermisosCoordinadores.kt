package mx.tec.app_sonrisas.ui.screens.lateral

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import mx.tec.app_sonrisas.ui.components.EncabezadoPantalla
import mx.tec.app_sonrisas.ui.components.TituloSeccion
import mx.tec.app_sonrisas.ui.viewmodel.Coordinador
import mx.tec.app_sonrisas.ui.viewmodel.PermisoCoordinador

@Composable
fun PermisosCoordinadoresScreen(
    coordinador: Coordinador,
    guardando: Boolean,
    error: String?,
    onCancelar: () -> Unit,
    onGuardar: (Set<PermisoCoordinador>) -> Unit,
) {
    val permisosConfirmados = coordinador.permisosActivos
    var activos by remember(coordinador.id, permisosConfirmados) {
        mutableStateOf(permisosConfirmados.orEmpty())
    }
    val puedeEditar = permisosConfirmados != null && !guardando
    val totalPermisos = PermisoCoordinador.entries.size

    BackHandler(enabled = guardando) {}

    fun cambiarPermiso(permiso: PermisoCoordinador, activo: Boolean) {
        activos = if (activo) activos + permiso else activos - permiso
    }

    Column(modifier = Modifier.fillMaxSize()) {
        EncabezadoPantalla {
            Button(
                onClick = onCancelar,
                enabled = !guardando,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary,
                ),
                modifier = Modifier.weight(1f),
            ) {
                Text("Cancelar")
            }
            Button(
                onClick = { onGuardar(activos) },
                enabled = puedeEditar && activos != permisosConfirmados,
                modifier = Modifier.weight(1f),
            ) {
                Text(if (guardando) "Guardando…" else "Guardar Cambios")
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${coordinador.nombre} (${coordinador.area})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${if (permisosConfirmados != null) activos.size else "—"} de $totalPermisos activos",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }

            TituloSeccion("Personal")
            PermisoCoordinador.entries.forEach { permiso ->
                val activo = permiso in activos
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = puedeEditar) { cambiarPermiso(permiso, !activo) }
                        .padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = permiso.etiqueta,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    Checkbox(
                        checked = activo,
                        enabled = puedeEditar,
                        onCheckedChange = { marcado -> cambiarPermiso(permiso, marcado) },
                    )
                }
            }

            val aviso = error ?: if (permisosConfirmados == null) {
                "No se pudieron consultar los permisos. Regresa a Coordinadores para reintentar."
            } else null
            if (aviso != null) {
                Text(
                    text = aviso,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}

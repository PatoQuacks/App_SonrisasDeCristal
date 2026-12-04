package mx.tec.app_sonrisas.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.tec.app_sonrisas.navigation.Pantalla
import mx.tec.app_sonrisas.ui.viewmodel.AsistenciaOfflineViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.tec.app_sonrisas.ui.viewmodel.RegistroAsistencia
import mx.tec.app_sonrisas.ui.viewmodel.EstadoAsistencia
import java.time.LocalDate
import java.time.ZoneId
import androidx.compose.runtime.getValue

@Composable
fun PantallaEjemplo(pantalla: Pantalla, descripcion: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = pantalla.icono,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(16.dp))
        Text(pantalla.titulo, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            descripcion,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(32.dp))

        val offlineVm: AsistenciaOfflineViewModel = viewModel()
        val empleados by offlineVm.empleadosSucursal.collectAsStateWithLifecycle()
        val pendientes by offlineVm.pendientesCount.collectAsStateWithLifecycle()
        val token = "TU_TOKEN_AQUI"
        val sucursalId = 1
        val usuarioActualId = 1

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Empleados en Room: ${empleados.size} | Pendientes: $pendientes")

            Button(
                enabled = empleados.isNotEmpty(),
                onClick = {
                    val empId = empleados.first().id
                    
                    val registros = mapOf(
                        empId to RegistroAsistencia(EstadoAsistencia.Presente)
                    )
                    
                    offlineVm.registrarLote(
                        registros = registros,
                        token = token,
                        registeredBy = usuarioActualId,
                        fecha = LocalDate.now(),
                        zona = ZoneId.systemDefault(),
                        esperarSync = true,
                        onListo = {}
                    )
                }
            ) {
                Text("Guardar asistencia local")
            }

            Button(onClick = {
                offlineVm.sincronizarTodo(token = token, sucursalId = sucursalId)
            }) {
                Text("3. Sincronizar pendientes (POST /sync)")
            }
        }
    }
}

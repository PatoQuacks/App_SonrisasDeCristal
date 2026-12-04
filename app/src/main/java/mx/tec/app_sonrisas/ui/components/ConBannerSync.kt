package mx.tec.app_sonrisas.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.tec.app_sonrisas.ui.viewmodel.AsistenciaOfflineViewModel

@Composable
fun ConBannerSync(
    offline: AsistenciaOfflineViewModel,
    token: String,
    content: @Composable () -> Unit,
) {
    val contexto = LocalContext.current
    val pendientes by offline.pendientesCount.collectAsStateWithLifecycle()
    val sincronizando by offline.sincronizando.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        if (pendientes > 0) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (pendientes == 1) "1 registro pendiente por sincronizar"
                                   else "$pendientes registros pendientes por sincronizar",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            enabled = !sincronizando && token.isNotBlank(),
                            onClick = {
                                offline.sincronizarPendientesDetallado(token) { res ->
                                    val msg = when {
                                        res.errorRed ->
                                            "Sin conexión. Se sincronizará al volver la red."
                                        res.rechazados > 0 && res.sincronizados == 0 ->
                                            "El servidor rechazó ${res.rechazados} registro(s)."
                                        res.sincronizados > 0 && res.rechazados > 0 ->
                                            "${res.sincronizados} sincronizados, ${res.rechazados} rechazados."
                                        res.sincronizados == 1 ->
                                            "1 registro sincronizado"
                                        res.sincronizados > 1 ->
                                            "${res.sincronizados} registros sincronizados"
                                        else ->
                                            "No había registros pendientes"
                                    }
                                    Toast.makeText(contexto, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                        ) { Text(if (sincronizando) "Sincronizando…" else "Sincronizar ahora") }
                    }
                    if (sincronizando) LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            }
        }
        Box(Modifier.weight(1f)) { content() }
    }
}

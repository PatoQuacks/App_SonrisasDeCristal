package mx.tec.app_sonrisas.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import mx.tec.app_sonrisas.ui.viewmodel.AsistenciaOfflineViewModel

private data class EstiloBanner(
    val fondo: Color,
    val icono: ImageVector,
    val texto: String,
    val mostrarProgreso: Boolean = false,
)

@Composable
fun ConBannerSync(
    offline: AsistenciaOfflineViewModel,
    @Suppress("UNUSED_PARAMETER") token: String = "",
    content: @Composable () -> Unit,
) {
    val pendientes by offline.pendientesCount.collectAsStateWithLifecycle()
    val sincronizando by offline.sincronizando.collectAsStateWithLifecycle()
    val hayInternet = rememberHayInternet()

    var habiaPendientes by remember { mutableStateOf(false) }
    var mostrarSincronizado by remember { mutableStateOf(false) }

    LaunchedEffect(pendientes, sincronizando, hayInternet) {
        when {
            !hayInternet -> {
                mostrarSincronizado = false
                if (pendientes > 0) habiaPendientes = true
            }
            pendientes > 0 -> {
                habiaPendientes = true
                mostrarSincronizado = false
            }
            habiaPendientes && !sincronizando -> {
                habiaPendientes = false
                mostrarSincronizado = true
            }
        }
    }

    LaunchedEffect(mostrarSincronizado) {
        if (mostrarSincronizado) {
            delay(2000L)
            mostrarSincronizado = false
        }
    }

    val estilo: EstiloBanner? = when {
        sincronizando && pendientes > 0 -> EstiloBanner(
            fondo = Color(0xFF1565C0),
            icono = Icons.Filled.Refresh,
            texto = "Sincronizando datos...",
            mostrarProgreso = true,
        )
        !hayInternet && pendientes > 0 -> EstiloBanner(
            fondo = Color(0xFF37474F),
            icono = Icons.Filled.Info,
            texto = if (pendientes == 1) {
                "Modo offline · 1 registro esperando sincronizar"
            } else {
                "Modo offline · $pendientes registros esperando sincronizar"
            },
        )
        !hayInternet -> EstiloBanner(
            fondo = Color(0xFF37474F),
            icono = Icons.Filled.Info,
            texto = "Modo offline · Esperando conexión",
        )
        pendientes > 0 -> EstiloBanner(
            fondo = Color(0xFF1565C0),
            icono = Icons.Filled.Refresh,
            texto = "Esperando sincronizar ($pendientes)...",
            mostrarProgreso = true,
        )
        mostrarSincronizado -> EstiloBanner(
            fondo = Color(0xFF2E7D32),
            icono = Icons.Filled.CheckCircle,
            texto = "Datos sincronizados",
        )
        else -> null
    }

    Column(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = estilo != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            estilo?.let { banner ->
                Surface(
                    color = banner.fondo,
                    contentColor = Color.White,
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = banner.icono,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = banner.texto,
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        if (banner.mostrarProgreso) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = Color.White,
                                trackColor = Color.White.copy(alpha = 0.25f),
                            )
                        }
                    }
                }
            }
        }
        Box(Modifier.weight(1f)) { content() }
    }
}
package mx.tec.app_sonrisas.ui.components

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun rememberHayInternet(): Boolean {
    val contexto = LocalContext.current
    val cm = remember(contexto) {
        contexto.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    }
    var hayInternet by remember { mutableStateOf(tieneConexionActiva(cm)) }

    DisposableEffect(cm) {
        val mainHandler = Handler(Looper.getMainLooper())
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                mainHandler.post { hayInternet = true }
            }

            override fun onLost(network: Network) {
                mainHandler.post {
                    val activa = cm.activeNetwork
                    hayInternet = activa != null && activa != network && tieneConexionActiva(cm)
                }
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities,
            ) {
                if (network == cm.activeNetwork) {
                    val conectado = networkCapabilities.hasCapability(
                        NetworkCapabilities.NET_CAPABILITY_INTERNET,
                    )
                    mainHandler.post { hayInternet = conectado }
                }
            }
        }
        cm.registerDefaultNetworkCallback(callback)
        onDispose {
            runCatching { cm.unregisterNetworkCallback(callback) }
        }
    }

    return hayInternet
}

private fun tieneConexionActiva(cm: ConnectivityManager): Boolean {
    val red = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(red) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

@Composable
fun PantallaSinConexion(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxSize()
            // Intercepta cualquier toque para que no se pueda interactuar con lo de atrás
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = "Sin conexión",
                tint = Color(0xFF546E7A),
                modifier = Modifier.size(64.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Sin conexión a internet",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Conéctate a una red para ver y usar esta sección.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF607D8B),
                textAlign = TextAlign.Center,
            )
        }
    }
}

package mx.tec.app_sonrisas.ui.screens.lateral

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import mx.tec.app_sonrisas.ui.components.CampoFormulario

@Composable
fun AgregarSalaScreen(
    sucursal: String?,
    guardando: Boolean,
    errorApi: String?,
    onEditar: () -> Unit,
    onGuardar: (nombre: String, personalMinimo: Int) -> Unit,
) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var personalMinimo by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        if (!sucursal.isNullOrBlank()) {
            Text(sucursal, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(20.dp))
        }
        CampoFormulario(
            etiqueta = "Nombre de la sala",
            valor = nombre,
            onCambio = {
                nombre = it
                error = null
                onEditar()
            },
            habilitado = !guardando,
        )
        Spacer(Modifier.height(20.dp))
        CampoFormulario(
            etiqueta = "Personal mínimo requerido",
            valor = personalMinimo,
            onCambio = { texto ->
                personalMinimo = texto
                error = null
                onEditar()
            },
            tipoTeclado = KeyboardType.Number,
            habilitado = !guardando,
        )

        (error ?: errorApi)?.let { mensaje ->
            Spacer(Modifier.height(12.dp))
            Text(
                text = mensaje,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Spacer(Modifier.height(24.dp))

        Button(
            onClick = {
                val nombreLimpio = nombre.trim()
                val minimo = personalMinimo.toIntOrNull()
                error = when {
                    nombreLimpio.isEmpty() -> "Escribe el nombre de la sala."
                    nombreLimpio.length > 100 -> "El nombre debe tener máximo 100 caracteres."
                    minimo == null || minimo < 0 -> "Escribe un mínimo de personal de 0 o más."
                    else -> null
                }
                if (error == null && minimo != null) onGuardar(nombreLimpio, minimo)
            },
            enabled = !guardando,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (guardando) "Guardando…" else "Guardar sala")
        }
    }
}

package mx.tec.app_sonrisas.ui.components

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val formatoFecha = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@Composable
fun SelectorFecha(
    etiqueta: String,
    fecha: LocalDate?,
    habilitado: Boolean,
    onSeleccionar: (LocalDate) -> Unit,
    onQuitar: (() -> Unit)? = null,
    etiquetaQuitar: String = "Quitar fecha",
    error: String? = null,
) {
    val contexto = LocalContext.current
    Column {
        Text(etiqueta, style = MaterialTheme.typography.titleSmall)
        OutlinedButton(
            onClick = {
                val inicial = fecha ?: LocalDate.now()
                DatePickerDialog(
                    contexto,
                    { _, anio, mes, dia -> onSeleccionar(LocalDate.of(anio, mes + 1, dia)) },
                    inicial.year,
                    inicial.monthValue - 1,
                    inicial.dayOfMonth,
                ).show()
            },
            enabled = habilitado,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(fecha?.format(formatoFecha) ?: "Seleccionar fecha")
        }
        if (fecha != null && onQuitar != null) {
            TextButton(onClick = onQuitar, enabled = habilitado) { Text(etiquetaQuitar) }
        }
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

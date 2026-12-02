package mx.tec.app_sonrisas.ui.screens.lateral

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import mx.tec.app_sonrisas.data.model.CrearCapacitacionRequest.Companion.MAX_DESCRIPCION
import mx.tec.app_sonrisas.data.model.CrearCapacitacionRequest.Companion.MAX_NOMBRE
import mx.tec.app_sonrisas.ui.components.CampoFormulario
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val formatoFecha = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@Composable
fun AgregarCapacitacionScreen(
    guardando: Boolean,
    errorGuardar: String?,
    onCancelar: () -> Unit,
    onGuardar: (String, String, LocalDate?, LocalDate) -> Unit,
) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var diaInicio by rememberSaveable { mutableStateOf<Long?>(null) }
    var diaVencimiento by rememberSaveable { mutableStateOf<Long?>(null) }
    var mostrarErrores by rememberSaveable { mutableStateOf(false) }
    val inicio = diaInicio?.let(LocalDate::ofEpochDay)
    val vencimiento = diaVencimiento?.let(LocalDate::ofEpochDay)
    val errorNombre = when {
        nombre.isBlank() -> "Escribe el nombre de la capacitación."
        nombre.trim().length > MAX_NOMBRE -> "El nombre admite hasta $MAX_NOMBRE caracteres."
        else -> null
    }
    val errorDescripcion = when {
        descripcion.isBlank() -> "Escribe una descripción."
        descripcion.trim().length > MAX_DESCRIPCION -> "La descripción admite hasta $MAX_DESCRIPCION caracteres."
        else -> null
    }
    val errorVencimiento = when {
        vencimiento == null -> "Selecciona la fecha de vencimiento."
        inicio != null && vencimiento.isBefore(inicio) -> "El vencimiento debe ser igual o posterior al inicio."
        else -> null
    }

    BackHandler(enabled = guardando) {}

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CampoFormulario(
            etiqueta = "Nombre de la capacitación",
            valor = nombre,
            onCambio = { nombre = it },
            error = errorNombre.takeIf { mostrarErrores },
            habilitado = !guardando,
        )
        OutlinedTextField(
            value = descripcion,
            onValueChange = { descripcion = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Descripción") },
            minLines = 3,
            enabled = !guardando,
            isError = mostrarErrores && errorDescripcion != null,
            supportingText = errorDescripcion.takeIf { mostrarErrores }?.let { mensaje ->
                { Text(mensaje) }
            },
        )

        SelectorFechaCapacitacion(
            etiqueta = "Fecha de inicio (opcional)",
            fecha = inicio,
            habilitado = !guardando,
            onSeleccionar = { diaInicio = it.toEpochDay() },
            onQuitar = { diaInicio = null },
        )
        SelectorFechaCapacitacion(
            etiqueta = "Fecha de vencimiento",
            fecha = vencimiento,
            habilitado = !guardando,
            onSeleccionar = { diaVencimiento = it.toEpochDay() },
            error = errorVencimiento.takeIf { mostrarErrores },
        )

        if (errorGuardar != null) {
            Text(errorGuardar, color = MaterialTheme.colorScheme.error)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = onCancelar,
                enabled = !guardando,
                modifier = Modifier.weight(1f),
            ) {
                Text("Cancelar")
            }
            Button(
                onClick = {
                    mostrarErrores = true
                    if (errorNombre == null && errorDescripcion == null &&
                        errorVencimiento == null && vencimiento != null
                    ) {
                        onGuardar(nombre.trim(), descripcion.trim(), inicio, vencimiento)
                    }
                },
                enabled = !guardando,
                modifier = Modifier.weight(1f),
            ) {
                Text(if (guardando) "Guardando…" else "Guardar")
            }
        }
    }
}

@Composable
private fun SelectorFechaCapacitacion(
    etiqueta: String,
    fecha: LocalDate?,
    habilitado: Boolean,
    onSeleccionar: (LocalDate) -> Unit,
    onQuitar: (() -> Unit)? = null,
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
            TextButton(onClick = onQuitar, enabled = habilitado) { Text("Quitar fecha de inicio") }
        }
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

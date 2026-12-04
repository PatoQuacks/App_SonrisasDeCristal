package mx.tec.app_sonrisas.ui.screens.lateral

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.tec.app_sonrisas.ui.components.CampoFormulario
import mx.tec.app_sonrisas.ui.components.SelectorDesplegable
import mx.tec.app_sonrisas.ui.components.TituloSeccion
import mx.tec.app_sonrisas.ui.viewmodel.AgregarEmpleadoViewModel
import mx.tec.app_sonrisas.ui.viewmodel.NuevoEmpleado

// La API pide al menos 8 caracteres para cambiar una contraseña; se usa el mismo mínimo.
private const val MIN_CARACTERES_CONTRASENA = 8

// Formulario para dar de alta a un empleado de la sucursal. Está en tres partes:
//   1. Datos del empleado: nombre, turno, tipo de personal y sala (catálogos de la base).
//   2. Acceso a la app: correo y contraseña con los que el empleado iniciará sesión.
//   3. Botones: Cancelar / Guardar empleado.
// Al guardar se valida el formulario y se da de alta en la base (POST /employee, en
// AgregarEmpleadoViewModel). Si el correo ya existe, se avisa debajo del campo; si se
// guardó, se entrega el nombre con onEmpleadoAgregado y la navegación regresa a Empleados.
@Composable
fun AgregarEmpleadoScreen(
    token: String?,
    // id -> nombre, de GET /personnel-type.
    tiposDePersonal: Map<Int, String>,
    salas: Map<Int, String>,
    cargandoSalas: Boolean,
    errorSalas: String?,
    // id -> "Nombre (entrada – salida)", de GET /schedule.
    horarios: Map<Int, String>,
    cargandoCatalogos: Boolean,
    errorCatalogos: String?,
    correosRegistrados: Set<String>,
    onCancelar: () -> Unit,
    onEmpleadoAgregado: (nombre: String) -> Unit,
    onReintentarSalas: () -> Unit,
    onReintentarCatalogos: () -> Unit,
    onAgregarSala: (() -> Unit)?,
    viewModel: AgregarEmpleadoViewModel = viewModel(),
) {
    // Datos del empleado (rememberSaveable: no se pierden al girar el teléfono).
    var nombre by rememberSaveable { mutableStateOf("") }
    var tipoId by rememberSaveable { mutableStateOf<Int?>(null) }
    var salaId by rememberSaveable { mutableStateOf<Int?>(null) }
    var horarioId by rememberSaveable { mutableStateOf<Int?>(null) }

    // Acceso a la app.
    var correo by rememberSaveable { mutableStateOf("") }
    // La contraseña usa remember y no rememberSaveable a propósito: así no queda
    // en el estado que Android respalda cuando la app pasa a segundo plano.
    var contrasena by remember { mutableStateOf("") }

    // Los errores se muestran a partir del primer intento de guardar.
    var mostrarErrores by rememberSaveable { mutableStateOf(false) }

    // Una opción elegida solo cuenta si sigue en el catálogo que mandó la API.
    val tipoSeleccionado = tipoId?.takeIf { it in tiposDePersonal }
    val salaSeleccionada = salaId?.takeIf { it in salas }
    val horarioSeleccionado = horarioId?.takeIf { it in horarios }

    val errorNombre = if (nombre.isBlank()) "Escribe el nombre completo" else null
    val errorTipo = if (tipoSeleccionado == null) "Elige el tipo de personal" else null
    val errorSala = if (salaSeleccionada == null) "Elige la sala" else null
    val errorHorario = if (horarioSeleccionado == null) "Elige el turno" else null
    // La API exige un correo con "@" (es con lo que el empleado inicia sesión).
    val errorCorreo = when {
        correo.isBlank() -> "Escribe el correo del empleado"
        '@' !in correo || correo.startsWith('@') || correo.endsWith('@') -> "Escribe un correo válido"
        else -> null
    }
    val errorContrasena = if (contrasena.length < MIN_CARACTERES_CONTRASENA) {
        "La contraseña debe tener al menos $MIN_CARACTERES_CONTRASENA caracteres"
    } else {
        null
    }
    val formularioValido = listOf(
        errorNombre, errorTipo, errorSala, errorHorario, errorCorreo, errorContrasena,
    ).all { it == null }

    // Cuando la API confirma el alta, se entrega el nombre y se regresa a Empleados.
    val empleadoCreado = viewModel.empleadoCreado
    LaunchedEffect(empleadoCreado) {
        if (empleadoCreado != null) {
            viewModel.empleadoEntregado()
            onEmpleadoAgregado(empleadoCreado)
        }
    }

    val habilitado = !viewModel.guardando
    val colores = MaterialTheme.colorScheme
    // Aviso cuando un catálogo de la base todavía no llega o no se pudo cargar.
    val avisoCatalogos = when {
        cargandoCatalogos -> "Cargando turnos y tipos de personal…"
        errorCatalogos != null -> errorCatalogos
        else -> null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        // 1. Datos del empleado
        TituloSeccion("Datos del empleado")
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CampoFormulario(
                etiqueta = "Nombre completo",
                valor = nombre,
                onCambio = { nombre = it },
                error = errorNombre.siSeMuestra(mostrarErrores),
                capitalizacion = KeyboardCapitalization.Words,
                habilitado = habilitado,
            )
            SelectorDesplegable(
                etiqueta = "Turno",
                opciones = horarios.values.toList(),
                seleccion = horarioSeleccionado?.let { horarios[it] }.orEmpty(),
                onSeleccion = { horarioId = horarios.idDe(it) },
                error = errorHorario.siSeMuestra(mostrarErrores),
                textoVacio = if (horarios.isEmpty()) avisoCatalogos ?: "Sin turnos registrados" else "Elige el turno",
                habilitado = habilitado,
            )
            SelectorDesplegable(
                etiqueta = "Tipo de personal",
                opciones = tiposDePersonal.values.toList(),
                seleccion = tipoSeleccionado?.let { tiposDePersonal[it] }.orEmpty(),
                onSeleccion = { tipoId = tiposDePersonal.idDe(it) },
                error = errorTipo.siSeMuestra(mostrarErrores),
                textoVacio = if (tiposDePersonal.isEmpty()) {
                    avisoCatalogos ?: "Sin tipos de personal registrados"
                } else {
                    "Elige el tipo de personal"
                },
                habilitado = habilitado,
            )
            if (errorCatalogos != null) {
                TextButton(onClick = onReintentarCatalogos, enabled = habilitado) {
                    Text("Reintentar turnos y tipos de personal")
                }
            }
            if (salas.isEmpty()) {
                SinSalasRegistradas(
                    mensaje = when {
                        cargandoSalas -> "Cargando salas…"
                        errorSalas != null -> errorSalas
                        else -> "Todavía no hay salas registradas."
                    },
                    error = errorSala.siSeMuestra(mostrarErrores),
                )
            } else {
                SelectorDesplegable(
                    etiqueta = "Sala asignada",
                    opciones = salas.values.toList(),
                    seleccion = salaSeleccionada?.let { salas[it] }.orEmpty(),
                    onSeleccion = { salaId = salas.idDe(it) },
                    error = errorSala.siSeMuestra(mostrarErrores),
                    habilitado = habilitado,
                )
            }
            if (errorSalas != null) {
                TextButton(onClick = onReintentarSalas, enabled = habilitado) { Text("Reintentar salas") }
            }
            if (onAgregarSala != null) {
                OutlinedButton(onClick = onAgregarSala, enabled = habilitado) {
                    Text("+ Agregar sala")
                }
            }
        }

        // 2. Acceso a la app
        TituloSeccion("Acceso a la app")
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CampoFormulario(
                etiqueta = "Correo",
                valor = correo,
                onCambio = { texto ->
                    // Sin espacios; si cambia el correo, se quita el aviso de "ya existe".
                    correo = texto.filterNot { it.isWhitespace() }
                    viewModel.limpiarErrorCorreo()
                },
                tipoTeclado = KeyboardType.Email,
                error = viewModel.errorCorreo ?: errorCorreo.siSeMuestra(mostrarErrores),
                ayuda = "Con este correo el empleado iniciará sesión",
                habilitado = habilitado,
            )
            CampoFormulario(
                etiqueta = "Contraseña",
                valor = contrasena,
                onCambio = { contrasena = it },
                error = errorContrasena.siSeMuestra(mostrarErrores),
                ayuda = "Mínimo $MIN_CARACTERES_CONTRASENA caracteres",
                esContrasena = true,
                habilitado = habilitado,
            )
        }

        // Errores de conexión o del servidor.
        viewModel.errorGeneral?.let { mensaje ->
            Text(
                text = mensaje,
                style = MaterialTheme.typography.bodyMedium,
                color = colores.error,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        // 3. Botones
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = onCancelar,
                enabled = habilitado,
                modifier = Modifier.weight(1f),
            ) {
                Text("Cancelar")
            }
            Button(
                onClick = {
                    mostrarErrores = true
                    if (formularioValido &&
                        tipoSeleccionado != null && salaSeleccionada != null && horarioSeleccionado != null
                    ) {
                        viewModel.guardar(
                            token = token,
                            nuevo = NuevoEmpleado(
                                nombre = nombre.trim(),
                                correo = correo.lowercase(),
                                tipoPersonalId = tipoSeleccionado,
                                salaId = salaSeleccionada,
                                turnoId = horarioSeleccionado,
                            ),
                            contrasena = contrasena,
                            correosRegistrados = correosRegistrados,
                        )
                    }
                },
                enabled = habilitado,
                modifier = Modifier.weight(1f),
            ) {
                if (viewModel.guardando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = LocalContentColor.current,
                    )
                } else {
                    Text("Guardar empleado")
                }
            }
        }

        if (viewModel.guardando) {
            Text(
                text = "Guardando empleado en la base de datos…",
                style = MaterialTheme.typography.bodySmall,
                color = colores.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            )
        }
    }
}

@Composable
private fun SinSalasRegistradas(
    mensaje: String,
    error: String?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Sala asignada",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Text(
            text = mensaje,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        error?.let { mensaje ->
            Text(
                text = mensaje,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

// Pop-up que se muestra en Empleados después de dar de alta a alguien.
@Composable
fun AvisoEmpleadoAgregado(nombre: String, onCerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCerrar,
        icon = { Icon(Icons.Filled.CheckCircle, contentDescription = null) },
        title = { Text("Empleado agregado") },
        text = { Text("Empleado $nombre agregado exitosamente") },
        confirmButton = {
            TextButton(onClick = onCerrar) { Text("Aceptar") }
        },
    )
}

// El mensaje de error solo se muestra después del primer intento de guardar.
private fun String?.siSeMuestra(mostrarErrores: Boolean): String? = if (mostrarErrores) this else null

// Busca el id de una opción del catálogo a partir del nombre que se eligió en la lista.
private fun Map<Int, String>.idDe(nombre: String): Int? = entries.firstOrNull { it.value == nombre }?.key

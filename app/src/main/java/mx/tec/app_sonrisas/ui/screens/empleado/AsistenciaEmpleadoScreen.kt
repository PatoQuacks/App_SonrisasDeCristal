package mx.tec.app_sonrisas.ui.screens.empleado

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import mx.tec.app_sonrisas.data.location.EstadoUbicacionAsistencia
import mx.tec.app_sonrisas.data.location.UbicacionAsistencia
import mx.tec.app_sonrisas.data.model.RegistroAsistenciaPersonal
import mx.tec.app_sonrisas.data.model.Usuario
import mx.tec.app_sonrisas.data.repository.DIAS_HISTORIAL_PERSONAL
import mx.tec.app_sonrisas.ui.viewmodel.AsistenciaEmpleadoViewModel
import mx.tec.app_sonrisas.ui.viewmodel.ConsultaAsistencia
import java.time.Instant
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val idiomaFecha = Locale.forLanguageTag("es-MX")
private val formatoFecha = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", idiomaFecha)
private val formatoFechaCorta = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", idiomaFecha)
private val formatoHora = DateTimeFormatter.ofPattern("h:mm a", Locale.US)

@Composable
fun AsistenciaEmpleadoScreen(
    usuario: Usuario,
    token: String?,
    viewModel: AsistenciaEmpleadoViewModel = viewModel(),
) {
    val sucursal = usuario.sucursal
    val contexto = LocalContext.current
    val actividad = LocalActivity.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val ubicacion = remember(contexto.applicationContext) { UbicacionAsistencia(contexto.applicationContext) }
    val estadoUbicacion = viewModel.estadoUbicacion
    var permisoSolicitado by rememberSaveable { mutableStateOf(false) }
    val permisosUbicacion = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            viewModel.verificarUbicacion(ubicacion, sucursal)
        }
    }

    fun solicitarPermiso() {
        permisoSolicitado = true
        permisosUbicacion.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    LifecycleResumeEffect(viewModel, sucursal) {
        viewModel.verificarUbicacion(ubicacion, sucursal)
        onPauseOrDispose { viewModel.invalidarUbicacion() }
    }
    LaunchedEffect(estadoUbicacion, permisoSolicitado) {
        if (estadoUbicacion == EstadoUbicacionAsistencia.SIN_PERMISO && !permisoSolicitado &&
            lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        ) solicitarPermiso()
    }

    val zonaSucursal = remember(sucursal) { sucursal?.zonaId } ?: ZoneId.systemDefault()
    var instante by remember { mutableStateOf(Instant.now()) }
    val ahora = instante.atZone(zonaSucursal)
    val fechaSucursal = ahora.toLocalDate()
    val estado = viewModel.estado
    val hoy = (estado.hoy as? ConsultaAsistencia.Disponible)?.datos
    val fechaTrabajo = hoy?.fecha ?: fechaSucursal
    val tipos = MaterialTheme.typography
    val colores = MaterialTheme.colorScheme

    LaunchedEffect(Unit) {
        while (true) {
            instante = Instant.now()
            delay(1_000)
        }
    }
    LaunchedEffect(token, zonaSucursal, fechaSucursal) {
        viewModel.cargar(token, zonaSucursal)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colores.surface)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text(usuario.nombre ?: usuario.correo, style = tipos.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Empleado", style = tipos.bodyLarge, modifier = Modifier.padding(top = 4.dp))
        Text(
            sucursal?.nombre ?: if (sucursal == null) "Sucursal sin asignar" else "Nombre de sucursal no disponible",
            style = tipos.bodyLarge,
            color = colores.onSurfaceVariant,
        )

        HorizontalDivider(Modifier.padding(vertical = 14.dp))
        Text(
            fechaTrabajo.format(formatoFecha).replaceFirstChar { it.titlecase(idiomaFecha) },
            style = tipos.bodyLarge,
        )
        val horario = when (val consulta = estado.turno) {
            ConsultaAsistencia.Cargando -> "Consultando…"
            is ConsultaAsistencia.Error -> "No disponible"
            is ConsultaAsistencia.Disponible -> {
                val turno = consulta.datos
                val dia = turno?.dias?.firstOrNull { it.dia.diaSemana == fechaTrabajo.dayOfWeek }
                when {
                    turno == null -> "Sin turno asignado"
                    dia == null -> "Sin turno para hoy"
                    else -> "${LocalTime.parse(dia.entrada).format(formatoHora)} – " +
                        LocalTime.parse(dia.salida).format(formatoHora)
                }
            }
        }
        FilaAsistencia("Turno asignado", horario, Modifier.padding(top = 10.dp))
        Text(
            "Estado de hoy",
            style = tipos.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
        )
        when (val consulta = estado.hoy) {
            ConsultaAsistencia.Cargando -> Text("Consultando asistencia…", style = tipos.bodyMedium)
            is ConsultaAsistencia.Error -> Text(consulta.mensaje, color = colores.error, style = tipos.bodyMedium)
            is ConsultaAsistencia.Disponible -> {
                val dia = consulta.datos
                val entrada = dia.entrada?.horaVisible(ahora.zone)
                    ?: if (dia.ausencia) "Ausencia registrada" else "Aún no registrada"
                FilaAsistencia("Entrada", entrada)
                FilaAsistencia("Salida", dia.salida?.horaVisible(ahora.zone) ?: "—")
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Hora actual", style = tipos.bodyLarge, color = colores.onSurfaceVariant)
            Text(ahora.format(formatoHora), style = tipos.displayMedium, textAlign = TextAlign.Center)
        }
        Button(
            onClick = { viewModel.registrar(token, zonaSucursal, ubicacion, sucursal) },
            enabled = hoy != null && hoy.salida == null && !hoy.ausencia && !estado.guardando &&
                estadoUbicacion == EstadoUbicacionAsistencia.DENTRO,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).heightIn(min = 48.dp),
        ) {
            Text(
                when {
                    estado.guardando -> "Registrando…"
                    hoy?.salida != null -> "Asistencia registrada"
                    hoy?.ausencia == true -> "Ausencia registrada"
                    hoy?.entrada != null -> "Registrar salida"
                    else -> "Registrar entrada"
                },
            )
        }
        EstadoUbicacion(
            estado = estadoUbicacion,
            onVerificar = { viewModel.verificarUbicacion(ubicacion, sucursal) },
            onPedirPermiso = {
                if (permisoSolicitado && actividad != null &&
                    !ActivityCompat.shouldShowRequestPermissionRationale(actividad, Manifest.permission.ACCESS_FINE_LOCATION)
                ) {
                    contexto.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", contexto.packageName, null)),
                    )
                } else {
                    solicitarPermiso()
                }
            },
            onActivarUbicacion = { contexto.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) },
        )
        estado.mensajeRegistro?.let { mensaje ->
            Text(mensaje, Modifier.padding(top = 8.dp), color = colores.error, style = tipos.bodyMedium)
        }

        HorizontalDivider(Modifier.padding(vertical = 14.dp))
        when (val anterior = estado.anterior) {
            is ConsultaAsistencia.Disponible -> {
                val dia = anterior.datos
                FilaAsistencia("Último registro", dia?.fecha?.format(formatoFechaCorta).orEmpty(), destacar = true)
                if (dia == null) {
                    Text("Sin registros en los $DIAS_HISTORIAL_PERSONAL días anteriores.", style = tipos.bodyMedium)
                } else {
                    val entrada = dia.entrada?.horaVisible(ahora.zone)
                        ?: if (dia.ausencia) "Ausencia registrada" else "—"
                    FilaAsistencia("Entrada", entrada)
                    FilaAsistencia("Salida", dia.salida?.horaVisible(ahora.zone) ?: "—")
                }
            }
            else -> {
                FilaAsistencia("Último registro", "", destacar = true)
                val mensaje = if (anterior is ConsultaAsistencia.Error) anterior.mensaje else "Consultando…"
                Text(mensaje, style = tipos.bodyMedium, color = colores.onSurfaceVariant)
            }
        }
        if (estado.hoy is ConsultaAsistencia.Error ||
            estado.turno is ConsultaAsistencia.Error ||
            estado.anterior is ConsultaAsistencia.Error ||
            estado.mensajeRegistro != null
        ) {
            TextButton(onClick = { viewModel.cargar(token, zonaSucursal) }, enabled = !estado.guardando) {
                Text("Reintentar consulta")
            }
        }
    }
}

@Composable
private fun EstadoUbicacion(
    estado: EstadoUbicacionAsistencia,
    onVerificar: () -> Unit,
    onPedirPermiso: () -> Unit,
    onActivarUbicacion: () -> Unit,
) {
    val colores = MaterialTheme.colorScheme
    val mensaje = when (estado) {
        EstadoUbicacionAsistencia.SIN_VERIFICAR -> "Ubicación sin verificar"
        EstadoUbicacionAsistencia.VERIFICANDO -> "Verificando ubicación…"
        EstadoUbicacionAsistencia.DENTRO -> "Dentro de la estancia"
        EstadoUbicacionAsistencia.FUERA -> "Fuera de la estancia"
        EstadoUbicacionAsistencia.IMPRECISA -> "No pudimos confirmar tu ubicación. Intenta en un lugar más abierto."
        EstadoUbicacionAsistencia.SIN_PERMISO -> "Permite la ubicación precisa para registrar tu asistencia."
        EstadoUbicacionAsistencia.DESACTIVADA -> "La ubicación del dispositivo está desactivada."
        EstadoUbicacionAsistencia.NO_DISPONIBLE -> "No se pudo obtener tu ubicación."
        EstadoUbicacionAsistencia.SUCURSAL_SIN_COORDENADAS -> "La sucursal no tiene coordenadas configuradas."
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            mensaje,
            style = MaterialTheme.typography.bodyMedium,
            color = when (estado) {
                EstadoUbicacionAsistencia.DENTRO -> colores.primary
                EstadoUbicacionAsistencia.FUERA -> colores.error
                else -> colores.onSurfaceVariant
            },
            textAlign = TextAlign.Center,
        )
        when (estado) {
            EstadoUbicacionAsistencia.SIN_PERMISO ->
                TextButton(onClick = onPedirPermiso) { Text("Permitir ubicación precisa") }
            EstadoUbicacionAsistencia.DESACTIVADA ->
                TextButton(onClick = onActivarUbicacion) { Text("Activar ubicación") }
            EstadoUbicacionAsistencia.SIN_VERIFICAR,
            EstadoUbicacionAsistencia.FUERA,
            EstadoUbicacionAsistencia.IMPRECISA,
            EstadoUbicacionAsistencia.NO_DISPONIBLE ->
                TextButton(onClick = onVerificar) { Text("Volver a verificar ubicación") }
            else -> Unit
        }
    }
}

private fun RegistroAsistenciaPersonal.horaVisible(zona: ZoneId): String =
    OffsetDateTime.parse(hora).atZoneSameInstant(zona).format(formatoHora)

@Composable
private fun FilaAsistencia(
    etiqueta: String,
    valor: String,
    modifier: Modifier = Modifier,
    destacar: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            etiqueta,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (destacar) FontWeight.SemiBold else FontWeight.Normal,
        )
        if (valor.isNotEmpty()) {
            Text(
                valor,
                modifier = Modifier.weight(1.4f),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.End,
            )
        }
    }
}

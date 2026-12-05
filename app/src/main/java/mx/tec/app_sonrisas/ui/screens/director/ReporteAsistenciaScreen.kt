package mx.tec.app_sonrisas.ui.screens.director

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import mx.tec.app_sonrisas.data.generarCsvDiario
import mx.tec.app_sonrisas.data.guardarCsv
import mx.tec.app_sonrisas.ui.viewmodel.DirectorViewModel

private data class FilaReporteCsv(
    val estancia: String,
    val responsable: String,
    val mes: String,
    val faltas: Int,
    val retardos: Int,
    val altas: Int,
    val bajas: Int,
    val presentesHoy: Int,
    val requeridos: Int
)

@Composable
fun ReporteAsistenciaScreen(
    viewModel: DirectorViewModel,
    onNavigateToSucursales: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var expandedSucursal by remember { mutableStateOf(false) }
    var expandedMes by remember { mutableStateOf(false) }
    
    val fechaLocal = java.time.LocalDate.parse(uiState.fechaInicio)
    val currentAnio = fechaLocal.year
    val currentMes = fechaLocal.monthValue

    val opcionesDesdeApi = if (uiState.sucursales.isNotEmpty()) {
        uiState.sucursales.map { Pair(it.id, it.name) }
    } else {
        uiState.coberturas.map {
            Pair(it.subsidiaryId, it.subsidiaryName ?: "Estancia #${it.subsidiaryId}")
        }
    }.distinctBy { it.first }

    val listaSucursales = listOf(Pair<Int?, String>(null, "Todas las estancias")) + opcionesDesdeApi
    val listaMeses = uiState.mesesDisponibles

    val sucursalId = uiState.sucursalSeleccionada
    
    androidx.compose.runtime.LaunchedEffect(sucursalId, currentAnio, currentMes) {
        viewModel.cargarReporteDiario(
            token = "",
            sucursalId = sucursalId,
            anio = currentAnio,
            mes = currentMes
        )
    }

    val sucursalSeleccionadaId = uiState.sucursalSeleccionada
    val rotacionesFiltradas = if (sucursalSeleccionadaId == null) {
        uiState.rotaciones
    } else {
        uiState.rotaciones.filter { it.subsidiaryId == sucursalId }
    }

    val altas = rotacionesFiltradas.sumOf { it.hires }
    val bajas = rotacionesFiltradas.sumOf { it.departures }
    val faltasRot = rotacionesFiltradas.sumOf { it.absentDays }

    val asistenciasFiltradas = if (sucursalId == null) {
        uiState.asistencias
    } else {
        uiState.asistencias.filter { it.subsidiaryId == sucursalId }
    }

    val retardos = asistenciasFiltradas.count {
        it.status.equals("LATE", ignoreCase = true) ||
            it.status.equals("retardo", ignoreCase = true)
    }
    val faltasAsist = asistenciasFiltradas.count {
        it.status.equals("ABSENT", ignoreCase = true) ||
            it.status.equals("falta", ignoreCase = true)
    }

    val faltas = if (faltasRot > 0) faltasRot else faltasAsist

    val estanciasParaCsv = if (sucursalId == null) {
        opcionesDesdeApi
    } else {
        opcionesDesdeApi.filter { it.first == sucursalId }
    }

    val filasCsv = estanciasParaCsv.map { (id, nombre) ->
        val cob = uiState.coberturas.find { it.subsidiaryId == id }
        val sub = uiState.sucursales.find { it.id == id }
        val rotSub = uiState.rotaciones.filter { it.subsidiaryId == id }
        val asisSub = uiState.asistencias.filter { it.subsidiaryId == id }

        val faltasRotSub = rotSub.sumOf { it.absentDays }
        val faltasAsisSub = asisSub.count {
            it.status.equals("ABSENT", ignoreCase = true) ||
                it.status.equals("falta", ignoreCase = true)
        }
        val retardosSub = asisSub.count {
            it.status.equals("LATE", ignoreCase = true) ||
                it.status.equals("retardo", ignoreCase = true)
        }

        FilaReporteCsv(
            estancia = nombre,
            responsable = sub?.manager?.name ?: cob?.responsable ?: "Sin asignar",
            mes = uiState.mesSeleccionadoFiltro,
            faltas = if (faltasRotSub > 0) faltasRotSub else faltasAsisSub,
            retardos = retardosSub,
            altas = rotSub.sumOf { it.hires },
            bajas = rotSub.sumOf { it.departures },
            presentesHoy = cob?.present ?: 0,
            requeridos = cob?.required ?: 0
        )
    }

    val crearArchivo = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val csv = generarCsvDiario(
                dias = uiState.reporteDiario,
                total = uiState.reporteTotal
            )
            scope.launch {
                guardarCsv(context, uri, csv)
                Toast.makeText(context, "Reporte guardado", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedCard(
                    modifier = Modifier
                        .weight(1.25f)
                        .fillMaxHeight(),
                    onClick = { expandedSucursal = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.outlinedCardColors(containerColor = Color.White)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SUCURSAL",
                                    fontSize = 10.sp,
                                    color = Color.Gray,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = uiState.sucursalSeleccionadaNombre,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 17.sp
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Seleccionar sucursal",
                                tint = Color.Gray
                            )
                        }
                        DropdownMenu(
                            expanded = expandedSucursal,
                            onDismissRequest = { expandedSucursal = false }
                        ) {
                            listaSucursales.forEach { opcion ->
                                DropdownMenuItem(
                                    text = { Text(opcion.second) },
                                    onClick = {
                                        viewModel.seleccionarSucursal(opcion.first, opcion.second)
                                        expandedSucursal = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedCard(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onClick = { expandedMes = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.outlinedCardColors(containerColor = Color.White)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "MES",
                                    fontSize = 10.sp,
                                    color = Color.Gray,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = uiState.mesSeleccionadoFiltro,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 17.sp
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Seleccionar mes",
                                tint = Color.Gray
                            )
                        }
                        DropdownMenu(
                            expanded = expandedMes,
                            onDismissRequest = { expandedMes = false }
                        ) {
                            listaMeses.forEachIndexed { index, mes ->
                                DropdownMenuItem(
                                    text = { Text(mes) },
                                    onClick = {
                                        viewModel.seleccionarMes("", index, mes)
                                        expandedMes = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "RESUMEN MENSUAL ${uiState.mesSeleccionadoFiltro.uppercase()}",
                fontSize = 11.sp,
                color = Color.Gray,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    MetricRow(title = "Faltas totales", value = faltas.toString())
                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.2f))
                    MetricRow(title = "Retardos", value = retardos.toString())
                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.2f))
                    MetricRow(title = "Altas", value = altas.toString())
                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.2f))
                    MetricRow(title = "Bajas", value = bajas.toString())
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            val puedeDescargar = sucursalSeleccionadaId != null &&
                !uiState.cargandoReporteDiario &&
                uiState.reporteDiario.isNotEmpty()

            Button(
                onClick = {
                    val mesSlug = uiState.mesSeleccionadoFiltro
                        .lowercase()
                        .replace(" ", "_")
                    crearArchivo.launch("reporte_$mesSlug.csv")
                },
                enabled = puedeDescargar,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF5C528F),
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = if (sucursalSeleccionadaId == null) {
                        "Selecciona una estancia para descargar"
                    } else {
                        "Descargar reporte"
                    },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun MetricRow(title: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, fontSize = 15.sp, color = Color.DarkGray)
        Text(text = value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.Black)
    }
}

package mx.tec.app_sonrisas.ui.screens.director

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mx.tec.app_sonrisas.ui.viewmodel.DirectorViewModel

@Composable
fun ReporteAsistenciaScreen(
    viewModel: DirectorViewModel,
    onNavigateToSucursales: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val reporte = uiState.reporteAsistencia

    var expandedSucursal by remember { mutableStateOf(false) }
    var expandedMes by remember { mutableStateOf(false) }

    val listaSucursales = listOf("Todas las estancias") + uiState.sucursales.map { it.nombre }
    val listaMeses = uiState.mesesDisponibles

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // --- ENCABEZADO SUPERIOR (Solo botones de navegación) ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.secondary)
                .padding(vertical = 16.dp, horizontal = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Button(
                    onClick = { onNavigateToSucursales() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(text = "Resumen de Cobertura", color = Color.White)
                }
                Button(
                    onClick = { /* Reportes */ },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = "Reportes",
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(16.dp)
        ) {
            // Filtros: Sucursal y Mes
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Tarjeta de Sucursal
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
                                    text = uiState.sucursalSeleccionadaFiltro,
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
                                    text = { Text(opcion) },
                                    onClick = {
                                        viewModel.seleccionarSucursal(opcion)
                                        expandedSucursal = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Tarjeta de Mes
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
                            listaMeses.forEach { mes ->
                                DropdownMenuItem(
                                    text = { Text(mes) },
                                    onClick = {
                                        viewModel.seleccionarMes(mes)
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
                    MetricRow(title = "Faltas totales", value = reporte?.faltasTotales?.toString() ?: "0")
                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.2f))
                    MetricRow(title = "Retardos", value = reporte?.retardos?.toString() ?: "0")
                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.2f))
                    MetricRow(title = "Altas", value = reporte?.altas?.toString() ?: "0")
                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.2f))
                    MetricRow(title = "Bajas", value = reporte?.bajas?.toString() ?: "0")
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // El botón "Descargar reporte completo" se ocultó temporalmente
            // hasta que se implemente la API real.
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
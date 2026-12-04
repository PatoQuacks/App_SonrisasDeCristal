package mx.tec.app_sonrisas.ui.screens.director

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mx.tec.app_sonrisas.data.model.CoberturaDto
import mx.tec.app_sonrisas.ui.viewmodel.DirectorViewModel

@Composable
fun SucursalesScreen(
    viewModel: DirectorViewModel,
    onNavigateToReportes: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(
            text = "Sucursales de la fundación",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Consulta las sucursales y su personal",
            fontSize = 14.sp,
            color = Color.Gray
        )

        Spacer(modifier = Modifier.height(16.dp))

        when {
            uiState.cargando && uiState.coberturas.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFF008989))
                }
            }

            uiState.error != null && uiState.coberturas.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = uiState.error ?: "Error al cargar sucursales",
                        color = Color(0xFFC62828),
                        fontSize = 14.sp
                    )
                }
            }

            uiState.coberturas.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No hay sucursales registradas",
                        color = Color.Gray,
                        fontSize = 14.sp
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = uiState.coberturas,
                        key = { it.subsidiaryId }
                    ) { cobertura ->
                        SucursalItem(cobertura = cobertura)
                        HorizontalDivider(color = Color(0xFFEEEEEE))
                    }
                }
            }
        }
    }
}

@Composable
fun SucursalItem(
    cobertura: CoberturaDto
) {
    var expandida by remember { mutableStateOf(false) }

    val nombre = cobertura.subsidiaryName ?: "Estancia #${cobertura.subsidiaryId}"
    val personalSuficiente = cobertura.required > 0 && cobertura.present >= cobertura.required
    val textoEstado = if (personalSuficiente) "Personal suficiente" else "Personal insuficiente"
    val colorEstado = if (personalSuficiente) Color(0xFF1B8A3D) else Color(0xFFC62828)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expandida = !expandida }
            .padding(vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = nombre,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color.Black
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${cobertura.present}/${cobertura.required} empleados",
                    fontSize = 14.sp,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = textoEstado,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colorEstado
                )
            }

            Icon(
                imageVector = if (expandida) {
                    Icons.Default.KeyboardArrowDown
                } else {
                    Icons.AutoMirrored.Filled.KeyboardArrowRight
                },
                contentDescription = null,
                tint = Color.Gray
            )
        }

        AnimatedVisibility(visible = expandida) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF4F7F7))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Responsable",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Text(
                        text = cobertura.responsable ?: "Sin asignar",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.Black
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Dirección",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Text(
                        text = cobertura.direccion ?: "Dirección no registrada",
                        fontSize = 14.sp,
                        color = Color.DarkGray
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = Color(0xFFE0E5E5)
                    )

                    Text(
                        text = "Asistencia de hoy",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DatoNumerico("Presentes", cobertura.present, Color(0xFF1B8A3D))
                        DatoNumerico("Faltas", cobertura.absent, Color(0xFFC62828))
                        DatoNumerico("Mínimo\nrequerido", cobertura.required, Color(0xFF00838F))
                        DatoNumerico("Personal\ncontratado", cobertura.assigned, Color(0xFF1A1A1A))
                    }
                }
            }
        }
    }
}

@Composable
private fun DatoNumerico(
    etiqueta: String,
    valor: Int,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = valor.toString(),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = etiqueta,
            fontSize = 11.sp,
            color = Color.Gray
        )
    }
}

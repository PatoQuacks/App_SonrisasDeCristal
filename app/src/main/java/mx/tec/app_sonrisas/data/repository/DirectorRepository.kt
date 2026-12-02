package mx.tec.app_sonrisas.data.repository

import mx.tec.app_sonrisas.data.model.ReporteAsistencia
import mx.tec.app_sonrisas.data.model.Sucursal

class DirectorRepository {

    private data class MetricasMensuales(
        val faltas: Int,
        val retardos: Int,
        val altas: Int,
        val bajas: Int
    )

    private val meses = listOf(
        "Mes en curso",
        "Noviembre 2026",
        "Octubre 2026",
        "Septiembre 2026",
        "Agosto 2026"
    )

    private val datosPorMes: Map<String, Map<String, MetricasMensuales>> = mapOf(
        "Mes en curso" to mapOf(
            "Estancia San Pedro" to MetricasMensuales(12, 8, 2, 1),
            "Estancia Santiago" to MetricasMensuales(22, 11, 3, 2),
            "Estancia Centro" to MetricasMensuales(15, 7, 2, 0),
            "Estancia Cumbres" to MetricasMensuales(20, 10, 3, 1),
            "Estancia Guadalupe" to MetricasMensuales(15, 6, 2, 1)
        ),
        "Noviembre 2026" to mapOf(
            "Estancia San Pedro" to MetricasMensuales(10, 6, 3, 0),
            "Estancia Santiago" to MetricasMensuales(19, 14, 2, 1),
            "Estancia Centro" to MetricasMensuales(11, 9, 1, 1),
            "Estancia Cumbres" to MetricasMensuales(17, 12, 4, 2),
            "Estancia Guadalupe" to MetricasMensuales(14, 8, 2, 0)
        ),
        "Octubre 2026" to mapOf(
            "Estancia San Pedro" to MetricasMensuales(14, 9, 1, 1),
            "Estancia Santiago" to MetricasMensuales(24, 17, 6, 2),
            "Estancia Centro" to MetricasMensuales(13, 8, 2, 1),
            "Estancia Cumbres" to MetricasMensuales(18, 11, 2, 3),
            "Estancia Guadalupe" to MetricasMensuales(16, 10, 3, 1)
        ),
        "Septiembre 2026" to mapOf(
            "Estancia San Pedro" to MetricasMensuales(9, 5, 4, 0),
            "Estancia Santiago" to MetricasMensuales(16, 10, 3, 1),
            "Estancia Centro" to MetricasMensuales(10, 6, 2, 0),
            "Estancia Cumbres" to MetricasMensuales(15, 9, 5, 2),
            "Estancia Guadalupe" to MetricasMensuales(12, 7, 2, 1)
        ),
        "Agosto 2026" to mapOf(
            "Estancia San Pedro" to MetricasMensuales(11, 7, 2, 1),
            "Estancia Santiago" to MetricasMensuales(21, 13, 4, 2),
            "Estancia Centro" to MetricasMensuales(14, 9, 3, 1),
            "Estancia Cumbres" to MetricasMensuales(19, 12, 2, 1),
            "Estancia Guadalupe" to MetricasMensuales(13, 8, 1, 2)
        )
    )

    fun getSucursales(): List<Sucursal> {
        return listOf(
            Sucursal(
                id = "1",
                nombre = "Estancia San Pedro",
                empleadosActual = 15,
                empleadosTotal = 15,
                estado = "Cobertura completa",
                esCoberturaCompleta = true
            ),
            Sucursal(
                id = "2",
                nombre = "Estancia Santiago",
                empleadosActual = 11,
                empleadosTotal = 14,
                estado = "Personal insuficiente",
                esCoberturaCompleta = false
            ),
            Sucursal(
                id = "3",
                nombre = "Estancia Centro",
                empleadosActual = 12,
                empleadosTotal = 12,
                estado = "Cobertura completa",
                esCoberturaCompleta = true
            ),
            Sucursal(
                id = "4",
                nombre = "Estancia Cumbres",
                empleadosActual = 9,
                empleadosTotal = 11,
                estado = "Personal insuficiente",
                esCoberturaCompleta = false
            ),
            Sucursal(
                id = "5",
                nombre = "Estancia Guadalupe",
                empleadosActual = 13,
                empleadosTotal = 13,
                estado = "Cobertura completa",
                esCoberturaCompleta = true
            )
        )
    }

    fun getMesesDisponibles(): List<String> = meses

    fun getReporteAsistencia(sucursalId: String, mes: String): ReporteAsistencia {
        val mesClave = mes.ifBlank { "Mes en curso" }
        val datosDelMes = datosPorMes[mesClave] ?: datosPorMes.getValue("Mes en curso")

        if (sucursalId == "Todas las estancias") {
            return ReporteAsistencia(
                sucursalSeleccionada = "Todas las estancias",
                mesSeleccionado = mesClave,
                faltasTotales = datosDelMes.values.sumOf { it.faltas },
                retardos = datosDelMes.values.sumOf { it.retardos },
                altas = datosDelMes.values.sumOf { it.altas },
                bajas = datosDelMes.values.sumOf { it.bajas }
            )
        }

        val metricas = datosDelMes[sucursalId] ?: MetricasMensuales(0, 0, 0, 0)
        return ReporteAsistencia(
            sucursalSeleccionada = sucursalId,
            mesSeleccionado = mesClave,
            faltasTotales = metricas.faltas,
            retardos = metricas.retardos,
            altas = metricas.altas,
            bajas = metricas.bajas
        )
    }
}
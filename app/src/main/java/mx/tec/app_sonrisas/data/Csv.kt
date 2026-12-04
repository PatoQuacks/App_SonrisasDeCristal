package mx.tec.app_sonrisas.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mx.tec.app_sonrisas.data.model.ReporteDiaDto
import mx.tec.app_sonrisas.data.model.ReporteTotalDto

private fun celda(valor: Any?): String {
    val texto = valor?.toString() ?: ""
    return if (texto.any { it in ",\"\n" }) {
        "\"" + texto.replace("\"", "\"\"") + "\""
    } else {
        texto
    }
}

fun <T> List<T>.aCsv(
    encabezados: List<String>,
    columnas: (T) -> List<Any?>
): String = buildString {
    appendLine(encabezados.joinToString(",") { celda(it) })
    this@aCsv.forEach { item ->
        appendLine(columnas(item).joinToString(",") { celda(it) })
    }
}

suspend fun guardarCsv(context: Context, uri: Uri, csv: String) {
    withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.use { salida ->
            salida.write(csv.toByteArray(Charsets.UTF_8))
        }
    }
}

fun generarCsvDiario(
    dias: List<ReporteDiaDto>,
    total: ReporteTotalDto? = null
): String {
    val sb = StringBuilder()
    sb.appendLine("Fecha,Presentes,Faltas,Altas,Bajas,,Resumen mensual,Total")

    val resumen = total ?: ReporteTotalDto(
        present = dias.sumOf { it.present },
        absences = dias.sumOf { it.absences },
        additions = dias.sumOf { it.additions },
        departures = dias.sumOf { it.departures }
    )

    val filasResumen = listOf(
        "Presentes" to resumen.present,
        "Faltas" to resumen.absences,
        "Altas" to resumen.additions,
        "Bajas" to resumen.departures
    )

    val totalFilas = maxOf(dias.size, filasResumen.size)
    for (i in 0 until totalFilas) {
        val dia = dias.getOrNull(i)
        val metrica = filasResumen.getOrNull(i)

        val columnasDia = if (dia != null) {
            listOf(
                celda(dia.date),
                celda(dia.present),
                celda(dia.absences),
                celda(dia.additions),
                celda(dia.departures)
            )
        } else {
            listOf("", "", "", "", "")
        }

        val columnasTotal = if (metrica != null) {
            listOf("", celda(metrica.first), celda(metrica.second))
        } else {
            listOf("", "", "")
        }

        sb.appendLine((columnasDia + columnasTotal).joinToString(","))
    }

    return sb.toString()
}

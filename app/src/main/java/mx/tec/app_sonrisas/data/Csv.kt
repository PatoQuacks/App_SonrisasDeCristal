package mx.tec.app_sonrisas.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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

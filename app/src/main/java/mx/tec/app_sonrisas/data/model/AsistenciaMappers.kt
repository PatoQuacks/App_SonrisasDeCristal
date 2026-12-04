package mx.tec.app_sonrisas.data.model

import mx.tec.app_sonrisas.ui.viewmodel.EstadoAsistencia

fun EstadoAsistencia.aStatusApi(): String = when (this) {
    EstadoAsistencia.Presente -> "ON_TIME"
    EstadoAsistencia.Tardanza -> "LATE"
    else -> "ABSENT"
}

fun String.aEstadoUi(): EstadoAsistencia? = when (uppercase()) {
    "ON_TIME" -> EstadoAsistencia.Presente
    "LATE" -> EstadoAsistencia.Tardanza
    "ABSENT" -> EstadoAsistencia.Ausente
    else -> null
}

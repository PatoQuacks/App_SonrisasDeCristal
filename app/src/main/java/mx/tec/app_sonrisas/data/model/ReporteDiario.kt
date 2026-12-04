package mx.tec.app_sonrisas.data.model

import kotlinx.serialization.Serializable

@Serializable
data class ReporteDiarioDataResponse(
    val days: List<ReporteDiaDto> = emptyList(),
    val total: ReporteTotalDto? = null
)

@Serializable
data class ReporteDiaDto(
    val date: String,
    val present: Int = 0,
    val absences: Int = 0,
    val additions: Int = 0,
    val departures: Int = 0
)

@Serializable
data class ReporteTotalDto(
    val present: Int = 0,
    val absences: Int = 0,
    val additions: Int = 0,
    val departures: Int = 0
)
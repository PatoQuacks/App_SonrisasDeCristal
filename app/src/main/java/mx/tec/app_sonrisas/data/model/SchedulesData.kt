package mx.tec.app_sonrisas.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SchedulesData(
    val schedules: List<ScheduleDto> = emptyList(),
)

@Serializable
data class ScheduleDto(
    val id: Int,
    val name: String,
    val days: List<ScheduleDayDto> = emptyList(),
)

@Serializable
data class ScheduleDayDto(
    val day: String,
    @SerialName("entry_time") val entryTime: String,
    @SerialName("exit_time") val exitTime: String,
)
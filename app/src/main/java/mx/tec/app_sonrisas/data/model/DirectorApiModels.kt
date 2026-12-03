package mx.tec.app_sonrisas.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CoberturaDataResponse(
    @SerialName("sites") val sites: List<CoberturaDto> = emptyList()
)

@Serializable
data class RotacionDataResponse(
    @SerialName("rows") val rows: List<RotacionDto> = emptyList()
)

@Serializable
data class AsistenciaDataResponse(
    @SerialName("rows") val rows: List<AsistenciaReporteDto> = emptyList()
)

@Serializable
data class CoberturaDto(
    @SerialName("subsidiary_id") val subsidiaryId: Int,
    @SerialName("subsidiary_name") val subsidiaryName: String? = null,
    @SerialName("required") val required: Int = 0,
    @SerialName("assigned") val assigned: Int = 0,
    @SerialName("absent") val absent: Int = 0,
    @SerialName("present") val present: Int = 0,
    @SerialName("complete") val complete: Boolean = false,
    @SerialName("manager_name") val responsable: String? = null,
    @SerialName("address") val direccion: String? = null
)

@Serializable
data class RotacionDto(
    @SerialName("subsidiary_id") val subsidiaryId: Int,
    @SerialName("subsidiary_name") val subsidiaryName: String? = null,
    @SerialName("month") val month: String? = null,
    @SerialName("hires") val hires: Int = 0,
    @SerialName("departures") val departures: Int = 0,
    @SerialName("absent_days") val absentDays: Int = 0
)

@Serializable
data class AsistenciaReporteDto(
    @SerialName("subsidiary_id") val subsidiaryId: Int? = null,
    @SerialName("employee_id") val employeeId: Int? = null,
    @SerialName("employee_name") val employeeName: String? = null,
    @SerialName("date") val date: String = "",
    @SerialName("status") val status: String = "",
    @SerialName("reason") val reason: String? = null
)

@Serializable
data class SubsidiaryDataResponse(
    @SerialName("subsidiaries") val subsidiaries: List<SubsidiaryDto> = emptyList()
)

@Serializable
data class ManagerDto(
    @SerialName("id") val id: Int,
    @SerialName("name") val name: String = "",
    @SerialName("email") val email: String? = null
)

@Serializable
data class SubsidiaryDto(
    @SerialName("id") val id: Int,
    @SerialName("name") val name: String = "",
    @SerialName("timezone") val timezone: String? = null,
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null,
    @SerialName("direction") val direction: String? = null,
    @SerialName("manager") val manager: ManagerDto? = null
)

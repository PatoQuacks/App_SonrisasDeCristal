package mx.tec.app_sonrisas.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SyncRequest(
    val items: List<SyncItemRequest>
)

@Serializable
data class SyncItemRequest(
    @SerialName("client_uuid") val clientUuid: String,
    val type: String = "attendance",
    @SerialName("employee_id") val employeeId: Int,
    val status: String,
    @SerialName("occurred_at") val occurredAt: String,
    @SerialName("work_date") val workDate: String,
    val reason: String? = null
)

@Serializable
data class SyncDataResponse(
    val results: List<SyncResultItem> = emptyList()
)

@Serializable
data class SyncResultItem(
    val index: Int,
    @SerialName("client_uuid") val clientUuid: String,
    val status: String,
    val data: SyncResultAttendanceWrapper? = null
)

@Serializable
data class SyncResultAttendanceWrapper(
    val attendance: SyncAttendanceDto? = null
)

@Serializable
data class SyncAttendanceDto(
    val id: Int,
    @SerialName("employee_id") val employeeId: Int,
    val status: String,
    @SerialName("registered_by") val registeredBy: Int? = null,
    @SerialName("registered_at") val registeredAt: String? = null,
    @SerialName("occurred_at") val occurredAt: String,
    @SerialName("work_date") val workDate: String,
    val reason: String? = null,
    @SerialName("client_uuid") val clientUuid: String
)

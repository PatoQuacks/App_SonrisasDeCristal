package mx.tec.app_sonrisas.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AsistenciaBatchRequest(
    val records: List<AsistenciaRecordRequest>,
)

@Serializable
data class AsistenciaRecordRequest(
    @SerialName("employee_id") val employeeId: Int,
    val status: String,
    val reason: String? = null,
    @SerialName("occurred_at") val occurredAt: String? = null,
    @SerialName("client_uuid") val clientUuid: String? = null,
)
package mx.tec.app_sonrisas.data.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@Serializable
data class IncidenciasResponse(
    @SerialName("incidents") val incidencias: List<IncidenciaApi>,
    val total: Int,
)

@Serializable
data class IncidenciaApi(
    val id: Int,
    @SerialName("incident_type_name") val tipo: String? = null,
    @SerialName("description") val descripcion: String? = null,
    @SerialName("employee_ids") val empleadosIds: List<Int> = emptyList(),
    @SerialName("employees") val empleados: List<EmpleadoIncidencia> = emptyList(),
    @SerialName("occurred_at") val fechaIncidente: String? = null,
    @SerialName("registered_at") val fechaRegistro: String? = null,
    @SerialName("registered_by_name") val registradoPor: String? = null,
) {
    val nombresEmpleados: List<String>
        get() {
            val nombresPorId = empleados.associate { it.id to it.nombre }
            val ids = (empleadosIds + empleados.map { it.id }).distinct()
            return ids.map { id ->
                nombresPorId[id]?.takeIf { it.isNotBlank() } ?: "Empleado #$id"
            }
        }
}

@Serializable
data class EmpleadoIncidencia(
    val id: Int,
    @SerialName("name") val nombre: String? = null,
)

@Serializable
data class CrearIncidenciaRequest(
    @SerialName("incident_type_id") val tipoId: Int,
    @SerialName("employee_ids") val empleadosIds: List<Int>,
    @SerialName("description") val descripcion: String,
)

@Serializable
data class CrearIncidenciaResponse(
    @SerialName("incident") val incidencia: IncidenciaCreada,
)

@Serializable
data class IncidenciaCreada(val id: Int)

@Serializable
data class TipoIncidencia(
    val id: Int,
    @SerialName("name") val nombre: String,
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class TiposIncidenciaResponse(
    @SerialName("incident_types") @JsonNames("types") val tipos: List<TipoIncidencia>,
)

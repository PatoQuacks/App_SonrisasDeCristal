package mx.tec.app_sonrisas.data.model

import kotlinx.serialization.Serializable

/**
 * Objeto "data" retornado por el endpoint GET /employee.
 * Contiene la lista de empleados en la propiedad "employees".
 */
@Serializable
data class EmployeesDataResponse(
    val employees: List<Employee> = emptyList(),
    val total: Int? = null,
)

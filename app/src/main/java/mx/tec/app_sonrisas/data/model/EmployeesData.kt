package mx.tec.app_sonrisas.data.model

import kotlinx.serialization.Serializable

@Serializable
data class EmployeesData(
    val employees: List<Employee> = emptyList(),
    val total: Int = 0,
)
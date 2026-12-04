package mx.tec.app_sonrisas.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mx.tec.app_sonrisas.data.local.AppDatabase
import mx.tec.app_sonrisas.data.local.AsistenciaLocal
import mx.tec.app_sonrisas.data.local.EmpleadoLocal
import mx.tec.app_sonrisas.data.remote.RetrofitClient
import mx.tec.app_sonrisas.data.repository.AsistenciaOfflineRepository
import java.time.LocalDate

class AsistenciaOfflineViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.getInstance(app)
    private val repo = AsistenciaOfflineRepository(
        empleadoDao = db.empleadoDao(),
        asistenciaDao = db.asistenciaDao(),
        api = RetrofitClient.api
    )

    val empleados: StateFlow<List<EmpleadoLocal>> = repo.empleados.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val asistenciasHoy: StateFlow<List<AsistenciaLocal>> =
        repo.asistenciasPorFecha(LocalDate.now().toString()).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val pendientesCount: StateFlow<Int> = repo.pendientesCount.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        0
    )

    fun sincronizarEmpleados(token: String, sucursalId: Int? = null) {
        if (token.isBlank()) return
        viewModelScope.launch {
            repo.sincronizarEmpleados(token, sucursalId)
        }
    }

    fun sincronizarTodo(token: String, sucursalId: Int? = null) {
        if (token.isBlank()) return
        viewModelScope.launch {
            repo.enviarPendientes(token)
            repo.sincronizarEmpleados(token, sucursalId)
        }
    }

    fun guardarCatalogoEmpleados(lista: List<EmpleadoLocal>) {
        viewModelScope.launch {
            repo.guardarEmpleadosLocales(lista)
        }
    }

    fun registrarAsistencia(
        employeeId: Int,
        status: String,
        registeredBy: Int?,
        reason: String? = null,
        workDate: String = LocalDate.now().toString()
    ) {
        viewModelScope.launch {
            repo.tomarAsistencia(
                employeeId = employeeId,
                status = status,
                registeredBy = registeredBy,
                workDate = workDate,
                reason = reason
            )
        }
    }
}

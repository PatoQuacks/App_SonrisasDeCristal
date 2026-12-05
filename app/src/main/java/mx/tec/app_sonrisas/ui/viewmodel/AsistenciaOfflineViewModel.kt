package mx.tec.app_sonrisas.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import mx.tec.app_sonrisas.data.local.AppDatabase
import mx.tec.app_sonrisas.data.local.AsistenciaLocal
import mx.tec.app_sonrisas.data.local.EmpleadoLocal
import mx.tec.app_sonrisas.data.model.HorarioSucursal
import mx.tec.app_sonrisas.data.model.aStatusApi
import mx.tec.app_sonrisas.data.remote.RetrofitClient
import mx.tec.app_sonrisas.data.repository.AsistenciaOfflineRepository
import mx.tec.app_sonrisas.data.repository.ResultadoSync
import java.time.LocalDate
import java.time.ZoneId
import mx.tec.app_sonrisas.ui.viewmodel.RegistroAsistencia

class AsistenciaOfflineViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.getInstance(app)
    private val repo = AsistenciaOfflineRepository(
        empleadoDao = db.empleadoDao(),
        asistenciaDao = db.asistenciaDao(),
        api = RetrofitClient.api
    )

    private val prefs = app.getSharedPreferences("horarios_cache", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun guardarHorarios(sucursalId: Int?, lista: List<HorarioSucursal>) {
        if (sucursalId == null || lista.isEmpty()) return
        prefs.edit().putString("sucursal_$sucursalId", json.encodeToString(lista)).apply()
    }

    fun horariosCache(sucursalId: Int?): List<HorarioSucursal> = runCatching {
        prefs.getString("sucursal_$sucursalId", null)
            ?.let { json.decodeFromString<List<HorarioSucursal>>(it) }
    }.getOrNull().orEmpty()

    private val _sincronizando = MutableStateFlow(false)
    val sincronizando: StateFlow<Boolean> = _sincronizando.asStateFlow()

    private val _guardando = MutableStateFlow(false)
    val guardando: StateFlow<Boolean> = _guardando.asStateFlow()

    private val sucursalActual = MutableStateFlow<Int?>(null)
    private val fechaActual = MutableStateFlow(LocalDate.now().toString())
    private val usuarioActual = MutableStateFlow<Int?>(null)

    @Volatile
    private var tokenActual: String = ""

    @OptIn(ExperimentalCoroutinesApi::class)
    val empleadosSucursal: StateFlow<List<EmpleadoLocal>> = sucursalActual
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repo.empleadosPorSucursal(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val asistenciasHoy: StateFlow<List<AsistenciaLocal>> = fechaActual
        .flatMapLatest { repo.asistenciasPorFecha(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendientesCount: StateFlow<Int> = repo.pendientesCount.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        0
    )

    fun seleccionarContexto(sucursalId: Int?, fecha: LocalDate) {
        sucursalActual.value = sucursalId
        fechaActual.value = fecha.toString()
    }

    fun limpiarAlCerrarSesion() {
        viewModelScope.launch {
            repo.limpiarSesionLocal()
        }
    }

    fun actualizarSesion(token: String, usuarioId: Int?) {
        tokenActual = token
        usuarioActual.value = usuarioId
    }

    fun sincronizarPendientesDetallado(
        token: String,
        usuarioId: Int? = usuarioActual.value,
        onTerminado: (ResultadoSync) -> Unit = {},
    ) {
        if (token.isBlank()) {
            onTerminado(ResultadoSync(errorRed = true))
            return
        }
        if (!_sincronizando.compareAndSet(false, true)) return
        viewModelScope.launch {
            val resultado = try {
                val res = repo.enviarPendientesDetallado(token, usuarioId)
                if (res.conflictos > 0) {
                    val fecha = runCatching { LocalDate.parse(fechaActual.value) }
                        .getOrElse { LocalDate.now() }
                    repo.descargarAsistenciasDeHoy(token, sucursalActual.value, fecha)
                }
                res
            } finally {
                _sincronizando.value = false
            }
            onTerminado(resultado)
        }
    }

    fun sincronizarPendientes(token: String, onTerminado: (Int) -> Unit = {}) {
        if (token.isBlank() || _sincronizando.value) return
        viewModelScope.launch {
            _sincronizando.value = true
            val enviados = try { repo.enviarPendientes(token) } finally { _sincronizando.value = false }
            onTerminado(enviados)
        }
    }

    fun sincronizarTodo(
        token: String,
        sucursalId: Int? = null,
        fecha: LocalDate = LocalDate.now(),
        usuarioId: Int? = usuarioActual.value,
    ) {
        if (token.isBlank() || !_sincronizando.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                repo.enviarPendientesDetallado(token, usuarioId)
                repo.sincronizarEmpleados(token, sucursalId)
                repo.descargarAsistenciasDeHoy(token, sucursalId, fecha)
                repo.limpiarHistorialAnterior(fecha.toString())
            } finally { _sincronizando.value = false }
        }
    }

    fun registrarLote(
        registros: Map<Int, RegistroAsistencia>,
        token: String,
        registeredBy: Int?,
        fecha: LocalDate,
        zona: ZoneId,
        esperarSync: Boolean,
        onError: (Throwable) -> Unit = {},
        onListo: (Int) -> Unit,
    ) {
        if (registros.isEmpty() || !_guardando.compareAndSet(false, true)) return
        viewModelScope.launch {
            var guardados = 0
            var error: Throwable? = null
            try {
                registros.forEach { (id, r) ->
                    repo.tomarAsistencia(
                        employeeId = id,
                        status = if (r.motivo == "EXITED") "EXITED" else r.estado.aStatusApi(),
                        registeredBy = registeredBy,
                        workDate = fecha.toString(),
                        reason = if (r.motivo == "EXITED") null else r.motivo.trim().ifBlank { null },
                        zona = zona,
                    )
                    guardados++
                }
                if (esperarSync && token.isNotBlank()) {
                    val res = withTimeoutOrNull(8_000L) {
                        repo.enviarPendientesDetallado(token, registeredBy)
                    }
                    if (res != null && res.conflictos > 0) {
                        repo.descargarAsistenciasDeHoy(token, sucursalActual.value, fecha)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("SYNC_ROOM", "Error guardando lote offline", e)
                error = e
            } finally {
                _guardando.value = false
            }

            if (error != null) {
                onError(error)
                return@launch
            }

            onListo(guardados)

            if (!esperarSync && token.isNotBlank()) {
                val res = repo.enviarPendientesDetallado(token, registeredBy)
                if (res.conflictos > 0) {
                    repo.descargarAsistenciasDeHoy(token, sucursalActual.value, fecha)
                }
            }
        }
    }

    private val cm = app.getSystemService(ConnectivityManager::class.java)
    private val callbackRed = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val tk = tokenActual
            if (tk.isNotBlank()) {
                viewModelScope.launch {
                    kotlinx.coroutines.delay(1_500L)
                    sincronizarPendientesDetallado(tk)
                }
            }
        }
    }

    init {
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm?.registerNetworkCallback(request, callbackRed)
        }.onFailure {
            android.util.Log.w("SYNC_ROOM", "No se pudo registrar NetworkCallback", it)
        }
    }

    override fun onCleared() {
        runCatching { cm?.unregisterNetworkCallback(callbackRed) }
        super.onCleared()
    }
}

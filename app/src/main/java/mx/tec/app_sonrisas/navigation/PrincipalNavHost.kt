package mx.tec.app_sonrisas.navigation

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import kotlinx.coroutines.delay
import mx.tec.app_sonrisas.data.model.CrearCapacitacionRequest
import mx.tec.app_sonrisas.data.model.Usuario
import mx.tec.app_sonrisas.data.repository.AmbitoIncidenciasLocal
import mx.tec.app_sonrisas.ui.screens.inferior.AgregarIncidenciaScreen
import mx.tec.app_sonrisas.ui.screens.inferior.AsistenciaScreen
import mx.tec.app_sonrisas.ui.screens.inferior.EmpleadosScreen
import mx.tec.app_sonrisas.ui.screens.inferior.IncidenciasScreen
import mx.tec.app_sonrisas.ui.screens.inferior.InicioScreen
import mx.tec.app_sonrisas.ui.screens.inferior.PerfilScreen
import mx.tec.app_sonrisas.ui.screens.inferior.SalidasScreen
import mx.tec.app_sonrisas.ui.screens.lateral.AcercaDeScreen
import mx.tec.app_sonrisas.ui.screens.lateral.AgregarCapacitacionScreen
import mx.tec.app_sonrisas.ui.screens.lateral.AgregarEmpleadoScreen
import mx.tec.app_sonrisas.ui.screens.lateral.AvisoEmpleadoAgregado
import mx.tec.app_sonrisas.ui.screens.lateral.AgregarSalaScreen
import mx.tec.app_sonrisas.ui.screens.lateral.CapacitacionesScreen
import mx.tec.app_sonrisas.ui.screens.lateral.ConfiguracionScreen
import mx.tec.app_sonrisas.ui.screens.lateral.CoordinadoresScreen
import mx.tec.app_sonrisas.ui.screens.lateral.PermisosCoordinadoresScreen
import mx.tec.app_sonrisas.ui.screens.lateral.SalasScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.tec.app_sonrisas.ui.components.ConBannerSync
import mx.tec.app_sonrisas.ui.viewmodel.AsistenciaOfflineViewModel
import mx.tec.app_sonrisas.data.model.aEstadoUi
import mx.tec.app_sonrisas.ui.viewmodel.RegistroAsistencia
import mx.tec.app_sonrisas.ui.viewmodel.EstadoAsistencia
import mx.tec.app_sonrisas.ui.screens.director.ReporteAsistenciaScreen
import mx.tec.app_sonrisas.ui.screens.director.SucursalesScreen
import mx.tec.app_sonrisas.ui.screens.empleado.AsistenciaEmpleadoScreen
import mx.tec.app_sonrisas.ui.screens.empleado.CapacitacionesEmpleado
import mx.tec.app_sonrisas.ui.screens.navegarAPantalla
import mx.tec.app_sonrisas.ui.screens.regresarA
import mx.tec.app_sonrisas.ui.viewmodel.CapacitacionesViewModel
import mx.tec.app_sonrisas.ui.viewmodel.DirectorViewModel
import mx.tec.app_sonrisas.ui.viewmodel.IncidenciasViewModel
import mx.tec.app_sonrisas.ui.viewmodel.PermisoCoordinador
import mx.tec.app_sonrisas.ui.viewmodel.PersonalViewModel
import mx.tec.app_sonrisas.ui.viewmodel.ResponsableViewModel
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId


// Navegación de NIVEL 2: las pantallas que viven dentro de la parte principal.
// Este NavHost se dibuja en medio del Scaffold, entre la barra superior y la inferior.
@Composable
fun PrincipalNavHost(
    navController: NavHostController,
    usuario: Usuario?,
    token: String?,
    modifier: Modifier = Modifier,
) {
    val personal: PersonalViewModel = viewModel()
    val empleado = usuario?.takeIf { it.roleId == NivelUsuario.EMPLEADO }
    val esResponsable = usuario?.roleId == NivelUsuario.RESPONSABLE
    val esCoordinador = usuario?.roleId == NivelUsuario.COORDINADOR
    val sucursalId = usuario?.sucursal?.id
    val responsable: ResponsableViewModel = viewModel(key = "responsable-${usuario?.id}-$sucursalId")
    val zonaSucursal = usuario?.sucursal?.zonaId ?: ZoneId.systemDefault()
    val permisos = usuario?.permissions.orEmpty()
    val puedeCrearCapacitacion = sucursalId != null && !token.isNullOrBlank() &&
        (esResponsable || esCoordinador && PermisoCoordinador.CREAR_CAPACITACIONES.clave in permisos)
    val puedeRegistrarIncidencia = esResponsable ||
        (esCoordinador && !token.isNullOrBlank() && PermisoCoordinador.REGISTRAR_INCIDENCIAS.clave in permisos)
    val capacitaciones: CapacitacionesViewModel =
        viewModel(key = "capacitaciones-${usuario?.id}-$sucursalId")
    val incidencias: IncidenciasViewModel =
        viewModel(key = "incidencias-${usuario?.id}-$sucursalId")
    val offline: AsistenciaOfflineViewModel = viewModel()
    
    LaunchedEffect(token, usuario?.id) {
        offline.actualizarSesion(token.orEmpty(), usuario?.id)
    }

    NavHost(
        navController = navController,
        startDestination = destinoInicialPara(usuario),
        modifier = modifier,
    ) {
        composable(Pantalla.Configuracion.route) {
            ConfiguracionScreen(
                onVerPerfil = {
                    navController.navigate(Pantalla.Perfil.route) { launchSingleTop = true }
                },
                onVerAcercaDe = {
                    navController.navigate(Pantalla.AcercaDe.route) { launchSingleTop = true }
                },
            )
        }
        composable(Pantalla.AcercaDe.route) { AcercaDeScreen() }
        composable(Pantalla.Perfil.route) { PerfilScreen(usuario = usuario) }

        if (empleado != null) {
            composable(Pantalla.AsistenciaEmpleado.route) {
                AsistenciaEmpleadoScreen(usuario = empleado, token = token)
            }
            composable(Pantalla.Capacitaciones.route) {
                CapacitacionesEmpleado(token = token)
            }
            return@NavHost
        }

        // Barra inferior
        composable(Pantalla.Capacitaciones.route) {
            LaunchedEffect(token, sucursalId) {
                capacitaciones.cargar(token, sucursalId)
            }
            CapacitacionesScreen(
                sucursal = usuario?.sucursal?.nombre,
                capacitaciones = capacitaciones.capacitaciones,
                cargando = capacitaciones.cargando,
                error = capacitaciones.errorCarga,
                onReintentar = { capacitaciones.cargar(token, sucursalId) },
                onAgregar = if (puedeCrearCapacitacion) {
                    {
                        capacitaciones.prepararFormulario()
                        navController.navigate(Pantalla.AgregarCapacitacion.route) { launchSingleTop = true }
                    }
                } else {
                    null
                },
            )
        }
        composable(Pantalla.Inicio.route) {
            val fecha = LocalDate.now(zonaSucursal)
            LaunchedEffect(token, sucursalId, fecha) {
                capacitaciones.cargar(token, sucursalId)
                personal.actualizarInicio(token, sucursalId, fecha)
            }
            
            LaunchedEffect(token, sucursalId, fecha, usuario?.id) {
                offline.sincronizarTodo(token.orEmpty(), sucursalId, fecha, usuario?.id)
            }

            ConBannerSync(offline = offline, token = token.orEmpty()) {
                InicioScreen(
                    nombreResponsable = usuario?.nombre ?: usuario?.correo.orEmpty(),
                    plantel = usuario?.sucursal?.nombre ?: "Sucursal",
                    resumen = personal.resumenDelDia(fecha, capacitaciones.capacitaciones),
                    etiquetaUsuario = if (esCoordinador) "Coordinador:" else "Responsable:",
                    fecha = fecha,
                    actualizando = personal.actualizandoInicio,
                    onVerAusencias = { navController.navegarAPantalla(Pantalla.Asistencia) },
                    onVerCapacitaciones = { navController.navegarAPantalla(Pantalla.Capacitaciones) },
                )
            }
        }
        composable(Pantalla.Asistencia.route) { entrada ->
            val ahora by produceState(LocalDateTime.now(zonaSucursal), zonaSucursal) {
                while (true) {
                    value = LocalDateTime.now(zonaSucursal).withNano(0)
                    delay(1_000L)
                }
            }
            val fecha = ahora.toLocalDate()
            val contexto = LocalContext.current
            if (esCoordinador && !mostrarContenidoAsistencia(
                    personal, token, sucursalId, fecha, esCoordinador,
                    "No se pudo actualizar la asistencia desde la API.",
                )
            ) return@composable
            
            LaunchedEffect(token, sucursalId, fecha, usuario?.id) {
                offline.seleccionarContexto(sucursalId, fecha)
                offline.sincronizarTodo(token.orEmpty(), sucursalId, fecha, usuario?.id)
            }
            LaunchedEffect(token) { personal.cargarHorariosAsistencia(token) }
            LaunchedEffect(personal.horariosAsistencia) {
                offline.guardarHorarios(sucursalId, personal.horariosAsistencia)
            }

            val empleadosRoom by offline.empleadosSucursal.collectAsStateWithLifecycle()
            val asistenciasRoom by offline.asistenciasHoy.collectAsStateWithLifecycle()
            val guardando by offline.guardando.collectAsStateWithLifecycle()
            val horariosCache = remember(sucursalId) { offline.horariosCache(sucursalId) }
            val horarios = personal.horariosAsistencia.ifEmpty { horariosCache }
            val guardadas = remember(asistenciasRoom) {
                asistenciasRoom.mapNotNull { a ->
                    a.status.aEstadoUi()?.let { a.employeeId to RegistroAsistencia(it, a.reason.orEmpty()) }
                }.toMap()
            }

            val abrirSalidas = {
                if (navController.currentBackStackEntry == entrada) {
                    navController.navigate(Pantalla.Salidas.route) { launchSingleTop = true }
                }
            }
            ConBannerSync(offline = offline, token = token.orEmpty()) {
                AsistenciaScreen(
                    empleados = empleadosRoom,
                    horarios = horarios,
                    ahora = ahora,
                    asistenciaGuardada = guardadas,
                    guardando = guardando,
                    onCancelar = { navController.popBackStack() },
                    onGuardar = { registros, continuar, confirmar ->
                        offline.registrarLote(
                            registros, token.orEmpty(), usuario?.id, fecha, zonaSucursal, esperarSync = continuar,
                        ) { total ->
                            Toast.makeText(contexto, "Asistencia guardada", Toast.LENGTH_SHORT).show()
                            if (total > 0) {
                                confirmar()
                                if (continuar) abrirSalidas()
                            }
                        }
                    },
                    onAbrirSalidas = abrirSalidas,
                )
            }
        }
        composable(Pantalla.Salidas.route) {
            val contexto = LocalContext.current
            val ahora by produceState(LocalDateTime.now(zonaSucursal), zonaSucursal) {
                while (true) {
                    value = LocalDateTime.now(zonaSucursal).withNano(0)
                    delay(1_000L)
                }
            }
            val fecha = ahora.toLocalDate()
            if (esCoordinador && !mostrarContenidoAsistencia(
                    personal, token, sucursalId, fecha, esCoordinador,
                    "No se pudo actualizar la lista de salidas.",
                )
            ) return@composable
            
            val empleadosRoom by offline.empleadosSucursal.collectAsStateWithLifecycle()
            val asistenciasRoom by offline.asistenciasHoy.collectAsStateWithLifecycle()
            val guardando by offline.guardando.collectAsStateWithLifecycle()

            val idsConEntrada = asistenciasRoom
                .filter { it.status == "ON_TIME" || it.status == "LATE" }
                .map { it.employeeId }
                .toSet()

            val idsConSalida = asistenciasRoom
                .filter { it.status == "EXITED" }
                .map { it.employeeId }
                .toSet()

            val empleadosConSalidaPendiente = empleadosRoom.filter {
                it.id in idsConEntrada && it.id !in idsConSalida
            }

            ConBannerSync(offline = offline, token = token.orEmpty()) {
                SalidasScreen(
                    fecha = fecha,
                    empleados = empleadosConSalidaPendiente,
                    guardando = guardando,
                    onCancelar = { navController.popBackStack() },
                    onGuardar = { marcados, confirmar ->
                        val registros = marcados.associateWith {
                            RegistroAsistencia(EstadoAsistencia.Ausente, "EXITED")
                        }
                        
                        offline.registrarLote(
                            registros = registros,
                            token = token.orEmpty(), 
                            registeredBy = usuario?.id, 
                            fecha = fecha, 
                            zona = zonaSucursal, 
                            esperarSync = true
                        ) { total ->
                            val mensaje = if (total == 1) "Salida registrada" else "$total salidas registradas"
                            Toast.makeText(contexto, mensaje, Toast.LENGTH_SHORT).show()
                            if (total > 0) confirmar()
                        }
                    },
                )
            }
        }
        if (esResponsable || esCoordinador) {
            composable(Pantalla.AgregarCapacitacion.route) { entrada ->
                if (!puedeCrearCapacitacion) {
                    LaunchedEffect(entrada) { navController.regresarA(Pantalla.Capacitaciones) }
                    return@composable
                }
                LaunchedEffect(capacitaciones.guardado) {
                    if (capacitaciones.guardado && navController.currentBackStackEntry == entrada) {
                        navController.popBackStack()
                    }
                }
                AgregarCapacitacionScreen(
                    guardando = capacitaciones.guardando,
                    errorGuardar = capacitaciones.errorGuardar,
                    onCancelar = { navController.popBackStack() },
                    onGuardar = { nombre, descripcion, inicio, vencimiento ->
                        capacitaciones.guardar(
                            token,
                            CrearCapacitacionRequest(
                                nombre = nombre,
                                descripcion = descripcion,
                                inicio = inicio?.toString(),
                                vencimiento = vencimiento.toString(),
                                sucursalId = sucursalId,
                            ),
                        )
                    },
                )
            }
        }
        if (esResponsable || usuario?.roleId == NivelUsuario.COORDINADOR) {
            val ambito = AmbitoIncidenciasLocal(usuario.id, sucursalId)
            composable(Pantalla.Incidencias.route) {
                LaunchedEffect(token, usuario.id, sucursalId) {
                    incidencias.cargar(token, ambito)
                }
                IncidenciasScreen(
                    estado = incidencias.estado,
                    zonaSucursal = usuario.sucursal?.zonaId,
                    onReintentar = { incidencias.cargar(token, ambito) },
                    onAgregar = if (puedeRegistrarIncidencia) {
                        {
                            if (!incidencias.guardando) {
                                incidencias.prepararFormulario()
                                navController.navigate(Pantalla.AgregarIncidencia.route) { launchSingleTop = true }
                            }
                        }
                    } else {
                        null
                    },
                )
            }
            composable(Pantalla.AgregarIncidencia.route) { entrada ->
                if (!puedeRegistrarIncidencia) {
                    LaunchedEffect(entrada) { navController.regresarA(Pantalla.Incidencias) }
                    return@composable
                }
                LaunchedEffect(token, usuario.id, sucursalId) {
                    incidencias.cargarFormulario(token, sucursalId)
                }
                LaunchedEffect(incidencias.guardado) {
                    if (incidencias.guardado && navController.currentBackStackEntry == entrada) {
                        navController.popBackStack()
                    }
                }
                AgregarIncidenciaScreen(
                    estado = incidencias.formulario,
                    guardando = incidencias.guardando,
                    errorGuardar = incidencias.errorGuardar,
                    onReintentar = { incidencias.cargarFormulario(token, sucursalId) },
                    onCancelar = { navController.popBackStack() },
                    onGuardar = { tipoId, empleadosIds, descripcion ->
                        incidencias.guardar(token, ambito, tipoId, empleadosIds, descripcion)
                    },
                )
            }
        }

        // Menú lateral
        composable(Pantalla.Empleados.route) {
            // Se ejecuta automáticamente cada vez que el usuario navega e ingresa a esta pantalla
            LaunchedEffect(token) {
                if (token != null) {
                    personal.cargarEmpleados(token)
                }
                // Asistencia de hoy y quién la registró (GET /attendance, registered_by).
                personal.cargarAsistenciaEmpleados(token, sucursalId, LocalDate.now(zonaSucursal))
                // Nombres de los turnos de la base (GET /schedule).
                personal.cargarHorariosAsistencia(token)
            }
            val contextoEmpleados = LocalContext.current

            // Mostrar indicador de carga mientras se obtienen los empleados de la API
            if (personal.cargandoEmpleados) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else if (personal.errorEmpleados != null) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.Text(
                        text = "Error al cargar empleados:\n${personal.errorEmpleados}",
                        color = androidx.compose.material3.MaterialTheme.colorScheme.error,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            } else {
                EmpleadosScreen(
                    empleados = personal.empleados,
                    nombresRoles = personal.nombresRoles,
                    asistencia = personal.asistenciaEmpleados,
                    cargandoAsistencia = personal.cargandoAsistenciaEmpleados,
                    errorAsistencia = personal.errorAsistenciaEmpleados,
                    horarios = personal.nombresHorarios,
                    // Solo el Responsable puede dar de baja (write.employee.local).
                    puedeEliminar = esResponsable,
                    // El coordinador solo ve la asistencia de su sala.
                    salaPropia = if (esCoordinador) usuario?.salaId else null,
                    onEliminar = { empleado, motivo ->
                        personal.darDeBajaEmpleado(token, empleado, motivo) { aviso ->
                            Toast.makeText(contextoEmpleados, aviso, Toast.LENGTH_SHORT).show()
                        }
                    },
                )
            }

            // Pop-up después de dar de alta a un empleado en "Agregar empleado".
            personal.empleadoRecienAgregado?.let { nombre ->
                AvisoEmpleadoAgregado(
                    nombre = nombre,
                    onCerrar = personal::avisoEmpleadoMostrado,
                )
            }
        }
        composable(Pantalla.Coordinadores.route) {
            var reintento by remember { mutableIntStateOf(0) }
            val fecha = LocalDate.now(zonaSucursal)
            LaunchedEffect(token, sucursalId, fecha, reintento) {
                responsable.cargarCoordinadores(token, sucursalId, fecha)
            }
            CoordinadoresScreen(
                coordinadores = responsable.coordinadores,
                cargando = responsable.cargandoCoordinadores,
                error = responsable.errorCoordinadores,
                incidentes = responsable.incidentes,
                zonaSucursal = zonaSucursal,
                nombreResponsable = usuario?.nombre ?: "Responsable",
                plantel = usuario?.sucursal?.nombre ?: "Sucursal",
                onVerPermisos = { id ->
                    responsable.seleccionarCoordinador(id)
                    navController.navigate(Pantalla.PermisosCoordinadores.route) {
                        launchSingleTop = true
                    }
                },
                onReintentar = { reintento++ },
                onCargarIncidentes = { id -> responsable.cargarIncidentes(token, id) },
            )
        }
        composable(Pantalla.Salas.route) {
            LaunchedEffect(token) { personal.cargarSalas(token) }
            SalasScreen(
                salas = personal.salas,
                cargando = personal.cargandoSalas,
                error = personal.errorSalas,
                puedeAgregar = esResponsable,
                onReintentar = { personal.cargarSalas(token) },
                plantel = usuario?.sucursal?.nombre.orEmpty(),
            )
        }
        composable(Pantalla.PermisosCoordinadores.route) { entrada ->
            val coordinador = responsable.coordinadorSeleccionado
            if (coordinador == null) {
                LaunchedEffect(Unit) { navController.regresarA(Pantalla.Coordinadores) }
                return@composable
            }
            val contexto = LocalContext.current
            PermisosCoordinadoresScreen(
                coordinador = coordinador,
                guardando = responsable.guardandoPermisos,
                error = responsable.errorPermisos,
                onCancelar = { navController.regresarA(Pantalla.Coordinadores) },
                onGuardar = { activos ->
                    responsable.guardarPermisos(token, coordinador.id, activos) {
                        if (navController.currentBackStackEntry == entrada) {
                            Toast.makeText(contexto, "Permisos actualizados", Toast.LENGTH_SHORT).show()
                            navController.regresarA(Pantalla.Coordinadores)
                        }
                    }
                },
            )
        }
        composable(Pantalla.AgregarEmpleado.route) {
            // Catálogos de la base para el formulario: salas, tipos de personal y turnos.
            LaunchedEffect(token) {
                personal.cargarSalas(token)
                personal.cargarCatalogosEmpleado(token)
            }
            val abrirAgregarSala: (() -> Unit)? = if (esResponsable) {
                { navController.navigate(Pantalla.AgregarSala.route) { launchSingleTop = true } }
            } else {
                null
            }
            AgregarEmpleadoScreen(
                token = token,
                tiposDePersonal = personal.tiposPersonal,
                salas = personal.nombresSalas,
                cargandoSalas = personal.cargandoSalas,
                errorSalas = personal.errorSalas,
                horarios = personal.nombresHorarios,
                cargandoCatalogos = personal.cargandoCatalogos,
                errorCatalogos = personal.errorCatalogos,
                correosRegistrados = personal.correosRegistrados,
                onCancelar = { navController.popBackStack() },
                // Ya quedó en la base: aviso y de regreso a Empleados, que vuelve a pedir la lista.
                onEmpleadoAgregado = { nombre ->
                    personal.avisarEmpleadoAgregado(nombre)
                    navController.regresarA(Pantalla.Empleados)
                },
                onReintentarSalas = { personal.cargarSalas(token) },
                onReintentarCatalogos = { personal.cargarCatalogosEmpleado(token) },
                onAgregarSala = abrirAgregarSala,
            )
        }
        if (esResponsable) {
            composable(Pantalla.AgregarSala.route) { entrada ->
                val contexto = LocalContext.current.applicationContext
                LaunchedEffect(Unit) { personal.limpiarErrorSala() }
                AgregarSalaScreen(
                    sucursal = usuario.sucursal?.nombre,
                    guardando = personal.guardandoSala,
                    errorApi = personal.errorSala,
                    onEditar = personal::limpiarErrorSala,
                    onGuardar = { nombre, personalMinimo ->
                        personal.agregarSala(token, nombre, personalMinimo) {
                            if (navController.currentBackStackEntry == entrada) {
                                Toast.makeText(contexto, "Sala guardada", Toast.LENGTH_SHORT).show()
                                navController.popBackStack()
                            }
                        }
                    },
                )
            }
        }
        // --Vistas de director--
        composable(Pantalla.ReporteDirector.route) {
            val viewModel: DirectorViewModel = viewModel()
            LaunchedEffect(token) {
                if (!token.isNullOrBlank()) {
                    viewModel.cargarDatos(token)
                }
            }
            ReporteAsistenciaScreen(
                viewModel = viewModel,
                onNavigateToSucursales = {
                    navController.navigate(Pantalla.CoberturaDirector.route) {
                        popUpTo(Pantalla.ReporteDirector.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Pantalla.CoberturaDirector.route) {
            val viewModel: DirectorViewModel = viewModel()
            LaunchedEffect(token) {
                if (!token.isNullOrBlank()) {
                    viewModel.cargarDatos(token)
                }
            }
            SucursalesScreen(
                viewModel = viewModel,
                onNavigateToReportes = {
                    navController.navigate(Pantalla.ReporteDirector.route) {
                        popUpTo(Pantalla.CoberturaDirector.route) { inclusive = true }
                    }
                }
            )
        }


    }
}

@Composable
private fun mostrarContenidoAsistencia(
    personal: PersonalViewModel,
    token: String?,
    sucursalId: Int?,
    fecha: LocalDate,
    esCoordinador: Boolean,
    mensajeError: String,
): Boolean {
    val contexto = LocalContext.current
    var reintento by remember(token, sucursalId, fecha) { mutableIntStateOf(0) }
    val cargaCorrecta = key(token, sucursalId, fecha, reintento) {
        produceState<Boolean?>(null) {
            val correcto = personal.cargarAsistenciaSucursal(token, sucursalId, fecha)
            value = correcto
            if (!correcto && !esCoordinador) {
                Toast.makeText(contexto, mensajeError, Toast.LENGTH_SHORT).show()
            }
        }
    }.value
    if (!esCoordinador) return true

    val sinPermiso = personal.asistenciaDenegada(token, sucursalId, fecha)
    if (!sinPermiso && cargaCorrecta == true) return true

    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        when {
            sinPermiso -> Text(
                text = "No tienes permiso para ver esta pantalla. Habla con tu responsable.",
                textAlign = TextAlign.Center,
            )
            cargaCorrecta == null -> CircularProgressIndicator()
            else -> TextButton(onClick = { reintento++ }) {
                Text("$mensajeError Toca para reintentar.", textAlign = TextAlign.Center)
            }
        }
    }
    return false
}

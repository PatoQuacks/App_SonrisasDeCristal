package mx.tec.app_sonrisas.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import mx.tec.app_sonrisas.data.model.Usuario
import mx.tec.app_sonrisas.ui.components.DialogoResumenSincronizacion
import mx.tec.app_sonrisas.ui.components.RequiereInternet
import mx.tec.app_sonrisas.ui.screens.director.ReporteAsistenciaScreen
import mx.tec.app_sonrisas.ui.screens.director.SucursalesScreen
import mx.tec.app_sonrisas.ui.screens.inferior.AsistenciaScreen
import mx.tec.app_sonrisas.ui.screens.inferior.EmpleadosScreen
import mx.tec.app_sonrisas.ui.screens.inferior.IncidenciasScreen
import mx.tec.app_sonrisas.ui.screens.inferior.InicioScreen
import mx.tec.app_sonrisas.ui.screens.inferior.PerfilScreen
import mx.tec.app_sonrisas.ui.screens.inferior.SalidasScreen
import mx.tec.app_sonrisas.ui.screens.lateral.AcercaDeScreen
import mx.tec.app_sonrisas.ui.screens.lateral.AgregarCapacitacionScreen
import mx.tec.app_sonrisas.ui.screens.lateral.AgregarEmpleadoScreen
import mx.tec.app_sonrisas.ui.screens.lateral.AgregarSalaScreen
import mx.tec.app_sonrisas.ui.screens.lateral.AvisoEmpleadoAgregado
import mx.tec.app_sonrisas.ui.screens.lateral.CapacitacionesScreen
import mx.tec.app_sonrisas.ui.screens.lateral.ConfiguracionScreen
import mx.tec.app_sonrisas.ui.screens.lateral.CoordinadoresScreen
import mx.tec.app_sonrisas.ui.screens.lateral.PermisosCoordinadoresScreen
import mx.tec.app_sonrisas.ui.screens.lateral.SalasScreen
import mx.tec.app_sonrisas.ui.screens.navegarAPantalla
import mx.tec.app_sonrisas.ui.screens.regresarA
import mx.tec.app_sonrisas.ui.viewmodel.DirectorViewModel
import mx.tec.app_sonrisas.ui.viewmodel.PersonalViewModel
import mx.tec.app_sonrisas.ui.viewmodel.ResponsableViewModel
import java.time.LocalDate

@Composable
fun PrincipalNavHost(
    navController: NavHostController,
    usuario: Usuario?,
    token: String?,
    modifier: Modifier = Modifier,
) {
    val personal: PersonalViewModel = viewModel()
    val responsable: ResponsableViewModel = viewModel()
    val empleado = usuario?.takeIf { it.roleId == NivelUsuario.EMPLEADO }

    val hayInternet by personal.hayInternet.collectAsState()
    val pendientesSync by personal.pendientesSync.collectAsState()
    val esResponsable = usuario?.roleId == NivelUsuario.RESPONSABLE

    LaunchedEffect(hayInternet, token) {
        if (hayInternet) {
            personal.refrescarDesdeApi(token)
            personal.sincronizarPendientes(token)
        }
    }

    if (personal.resumenSincronizado.isNotEmpty()) {
        DialogoResumenSincronizacion(
            registros = personal.resumenSincronizado,
            onCerrar = personal::cerrarResumenSincronizacion,
        )
    }

    NavHost(
        navController = navController,
        startDestination = destinoInicialPara(usuario),
        modifier = modifier,
    ) {
        // Única pantalla habilitada sin conexión (exclusiva para el Responsable)
        composable(Pantalla.Asistencia.route) {
            RequiereInternet(hayInternet = hayInternet || esResponsable) {
                val fecha = LocalDate.now()
                AsistenciaScreen(
                    empleados = personal.empleados,
                    nombresRoles = personal.nombresRoles,
                    horarios = personal.horarios,
                    asistenciaGuardada = personal.asistenciaDelDia(fecha),
                    hayInternet = hayInternet,
                    pendientesSync = pendientesSync,
                    onSincronizar = { personal.sincronizarPendientes(token) },
                    onCancelar = { navController.popBackStack() },
                    onGuardar = { registros ->
                        personal.guardarAsistencia(registros, fecha, token)
                    },
                    onAbrirSalidas = { cambios ->
                        if (cambios != null) personal.guardarAsistencia(cambios, fecha, token)
                        navController.navigate(Pantalla.Salidas.route) { launchSingleTop = true }
                    },
                )
            }
        }

        composable(Pantalla.Inicio.route) {
            RequiereInternet(hayInternet) {
                InicioScreen(
                    nombreResponsable = responsable.nombreResponsable,
                    plantel = responsable.plantel,
                    onVerAusencias = { navController.navegarAPantalla(Pantalla.Asistencia) },
                    onVerCapacitaciones = { navController.navegarAPantalla(Pantalla.Capacitaciones) },
                )
            }
        }
        composable(Pantalla.Salidas.route) {
            RequiereInternet(hayInternet) {
                val fecha = LocalDate.now()
                SalidasScreen(
                    fecha = fecha,
                    empleados = personal.empleadosConSalidaPendiente(fecha),
                    nombresRoles = personal.nombresRoles,
                    onCancelar = { navController.popBackStack() },
                    onGuardar = { marcados -> personal.guardarSalidas(fecha, marcados) },
                )
            }
        }
        composable(Pantalla.Capacitaciones.route) {
            RequiereInternet(hayInternet) {
                CapacitacionesScreen(
                    capacitacionesNuevas = personal.capacitaciones,
                    onAgregar = {
                        navController.navigate(Pantalla.AgregarCapacitacion.route) {
                            launchSingleTop = true
                        }
                    },
                )
            }
        }
        composable(Pantalla.AgregarCapacitacion.route) {
            RequiereInternet(hayInternet) {
                AgregarCapacitacionScreen(
                    onCancelar = { navController.popBackStack() },
                    onGuardar = { nombre, fecha ->
                        personal.agregarCapacitacion(nombre, fecha)
                        navController.popBackStack()
                    },
                )
            }
        }
        composable(Pantalla.Incidencias.route) {
            RequiereInternet(hayInternet) {
                IncidenciasScreen(
                    empleados = personal.empleados,
                    incidenciasGuardadas = personal.incidencias,
                    onCancelar = { navController.popBackStack() },
                    onGuardar = personal::guardarIncidencias,
                )
            }
        }
        composable(Pantalla.Empleados.route) {
            RequiereInternet(hayInternet) {
                EmpleadosScreen(
                    empleados = personal.empleados,
                    nombresRoles = personal.nombresRoles,
                    asistencia = personal.asistencia,
                    horarios = personal.horarios,
                    onEliminar = { empleado -> personal.eliminarEmpleado(empleado.id) },
                )
                personal.empleadoRecienAgregado?.let { nombre ->
                    AvisoEmpleadoAgregado(
                        nombre = nombre,
                        onCerrar = personal::avisoEmpleadoMostrado,
                    )
                }
            }
        }
        composable(Pantalla.Coordinadores.route) {
            RequiereInternet(hayInternet) {
                CoordinadoresScreen(
                    coordinadores = responsable.coordinadores,
                    permisos = responsable.permisos,
                    totalPermisos = responsable.totalPermisos,
                    nombreResponsable = responsable.nombreResponsable,
                    plantel = responsable.plantel,
                    onVerPermisos = { nombre ->
                        responsable.seleccionarCoordinador(nombre)
                        navController.navigate(Pantalla.PermisosCoordinadores.route) {
                            launchSingleTop = true
                        }
                    },
                    onAsignar = {
                        navController.navigate(Pantalla.AgregarEmpleado.route) {
                            launchSingleTop = true
                        }
                    },
                )
            }
        }
        composable(Pantalla.Salas.route) {
            RequiereInternet(hayInternet) {
                SalasScreen(
                    salas = personal.salas,
                    empleados = personal.empleados,
                    plantel = responsable.plantel,
                )
            }
        }
        composable(Pantalla.PermisosCoordinadores.route) {
            RequiereInternet(hayInternet) {
                val coordinador = responsable.coordinadorSeleccionado
                PermisosCoordinadoresScreen(
                    coordinador = coordinador,
                    gruposDePermisos = responsable.gruposDePermisos,
                    permisosIniciales = responsable.permisosDe(coordinador.nombre),
                    onCancelar = { navController.regresarA(Pantalla.Coordinadores) },
                    onGuardar = { activos ->
                        responsable.guardarPermisos(coordinador.nombre, activos)
                        navController.regresarA(Pantalla.Coordinadores)
                    },
                )
            }
        }
        composable(Pantalla.AgregarEmpleado.route) {
            RequiereInternet(hayInternet) {
                AgregarEmpleadoScreen(
                    token = token,
                    tiposDePersonal = personal.nombresRoles.values.toList(),
                    salas = personal.nombresSalas,
                    horarios = personal.horarios,
                    correosRegistrados = personal.correosRegistrados,
                    onCancelar = { navController.popBackStack() },
                    onEmpleadoAgregado = { nuevo ->
                        personal.agregarEmpleado(nuevo)
                        navController.regresarA(Pantalla.Empleados)
                    },
                    onAgregarSala = {
                        navController.navigate(Pantalla.AgregarSala.route) { launchSingleTop = true }
                    },
                )
            }
        }
        composable(Pantalla.AgregarSala.route) {
            RequiereInternet(hayInternet) {
                AgregarSalaScreen(
                    coordinadores = responsable.coordinadores.map { it.nombre },
                    nombreRepetido = personal::existeSala,
                    onGuardar = { nombre, personalMinimo, coordinador ->
                        personal.agregarSala(nombre, personalMinimo, coordinador)
                        val anterior = navController.previousBackStackEntry?.destination?.route
                        if (anterior == Pantalla.AgregarEmpleado.route) {
                            navController.popBackStack()
                        } else {
                            navController.regresarA(Pantalla.Salas)
                        }
                    },
                )
            }
        }
        composable(Pantalla.Configuracion.route) {
            RequiereInternet(hayInternet) {
                ConfiguracionScreen(
                    onVerPerfil = {
                        navController.navigate(Pantalla.Perfil.route) { launchSingleTop = true }
                    },
                    onVerAcercaDe = {
                        navController.navigate(Pantalla.AcercaDe.route) { launchSingleTop = true }
                    },
                )
            }
        }
        composable(Pantalla.AcercaDe.route) {
            RequiereInternet(hayInternet) { AcercaDeScreen() }
        }
        composable(Pantalla.Perfil.route) {
            RequiereInternet(hayInternet) { PerfilScreen(usuario = usuario) }
        }
        composable(Pantalla.ReporteDirector.route) {
            RequiereInternet(hayInternet) {
                val viewModel: DirectorViewModel = viewModel()
                ReporteAsistenciaScreen(
                    viewModel = viewModel,
                    onNavigateToSucursales = {
                        navController.navigate(Pantalla.CoberturaDirector.route) {
                            popUpTo(Pantalla.ReporteDirector.route) { inclusive = true }
                        }
                    },
                )
            }
        }
        composable(Pantalla.CoberturaDirector.route) {
            RequiereInternet(hayInternet) {
                val viewModel: DirectorViewModel = viewModel()
                SucursalesScreen(
                    viewModel = viewModel,
                    onNavigateToReportes = {
                        navController.navigate(Pantalla.ReporteDirector.route) {
                            popUpTo(Pantalla.CoberturaDirector.route) { inclusive = true }
                        }
                    },
                )
            }
        }
    }
}
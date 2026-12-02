package mx.tec.app_sonrisas.navigation

import mx.tec.app_sonrisas.data.model.Usuario

object NivelUsuario {
    const val EMPLEADO = 1
    const val COORDINADOR = 2
    const val RESPONSABLE = 3
    const val DIRECTOR = 4
}

fun esDirector(usuario: Usuario?): Boolean =
    usuario?.roleId == NivelUsuario.DIRECTOR

fun destinoInicialPara(usuario: Usuario?): String =
    when {
        usuario?.roleId == NivelUsuario.EMPLEADO -> Pantalla.AsistenciaEmpleado.route
        esDirector(usuario) -> Pantalla.CoberturaDirector.route
        else -> Pantalla.Inicio.route
    }

fun obtenerBarraInferior(usuario: Usuario?): List<Pantalla> =
    when (usuario?.roleId) {
        NivelUsuario.EMPLEADO -> listOf(Pantalla.AsistenciaEmpleado, Pantalla.Capacitaciones)
        NivelUsuario.DIRECTOR -> listOf(
            Pantalla.CoberturaDirector,
            Pantalla.ReporteDirector,
            Pantalla.Perfil,
        )
        NivelUsuario.RESPONSABLE,
        NivelUsuario.COORDINADOR -> listOf(
            Pantalla.Inicio,
            Pantalla.Asistencia,
            Pantalla.Incidencias,
            Pantalla.Perfil,
        )
        else -> listOf(
            Pantalla.Inicio,
            Pantalla.Capacitaciones,
            Pantalla.Perfil,
        )
    }

fun obtenerMenuLateral(usuario: Usuario?): List<Pantalla> {
    val opciones = when (usuario?.roleId) {
        NivelUsuario.RESPONSABLE -> listOf(
            Pantalla.Empleados, Pantalla.Capacitaciones, Pantalla.Coordinadores, Pantalla.Salas,
        )
        NivelUsuario.COORDINADOR -> listOf(Pantalla.Empleados, Pantalla.Capacitaciones)
        else -> emptyList()
    }
    return opciones + listOf(Pantalla.Configuracion, Pantalla.AcercaDe)
}

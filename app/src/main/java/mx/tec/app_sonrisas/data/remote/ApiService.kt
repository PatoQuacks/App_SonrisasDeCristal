package mx.tec.app_sonrisas.data.remote

import kotlinx.serialization.json.JsonObject
import mx.tec.app_sonrisas.data.model.ActualizarPermisosCoordinadorRequest
import mx.tec.app_sonrisas.data.model.AsistenciaPersonalResponse
import mx.tec.app_sonrisas.data.model.AsistenciaSucursalResponse
import mx.tec.app_sonrisas.data.model.CapacitacionesEmpleadoResponse
import mx.tec.app_sonrisas.data.model.CoordinadoresResponse
import mx.tec.app_sonrisas.data.model.CrearCapacitacionRequest
import mx.tec.app_sonrisas.data.model.CrearCapacitacionResponse
import mx.tec.app_sonrisas.data.model.CrearIncidenciaRequest
import mx.tec.app_sonrisas.data.model.CrearIncidenciaResponse
import mx.tec.app_sonrisas.data.model.CrearSalaRequest
import mx.tec.app_sonrisas.data.model.CrearSalaResponse
import mx.tec.app_sonrisas.data.model.EmployeesDataResponse
import mx.tec.app_sonrisas.data.model.HorariosSucursalResponse
import mx.tec.app_sonrisas.data.model.IncidenciasResponse
import mx.tec.app_sonrisas.data.model.LoginDataResponse
import mx.tec.app_sonrisas.data.model.LoginRequest
import mx.tec.app_sonrisas.data.model.PerfilData
import mx.tec.app_sonrisas.data.model.PermisosCoordinadorResponse
import mx.tec.app_sonrisas.data.model.RegistrarAsistenciaSucursalRequest
import mx.tec.app_sonrisas.data.model.RegistrarSalidasSucursalRequest
import mx.tec.app_sonrisas.data.model.RegistroAsistenciaSucursalResponse
import mx.tec.app_sonrisas.data.model.RegistroPersonalResponse
import mx.tec.app_sonrisas.data.model.ReporteDiarioDataResponse
import mx.tec.app_sonrisas.data.model.SalasResponse
import mx.tec.app_sonrisas.data.model.SyncDataResponse
import mx.tec.app_sonrisas.data.model.SyncRequest
import mx.tec.app_sonrisas.data.model.TiposIncidenciaResponse
import mx.tec.app_sonrisas.data.model.TurnoPersonalResponse

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

// Las rutas de la API que usa la app.
interface ApiService {

    // Pública: correo + password -> token
    @POST("session")
    suspend fun login(@Body datos: LoginRequest): ApiResponse<LoginDataResponse>

    // Protegida: hay que mandar "Bearer <token>"
    @GET("session")
    suspend fun perfil(@Header("Authorization") auth: String): ApiResponse<PerfilData>

    // Enviamos el token para ser invalidado
    @DELETE("session")
    suspend fun logoff(@Header("Authorization") auth: String): NoDataApiResponse

    @GET("employee/me/schedule")
    suspend fun turnoPersonal(
        @Header("Authorization") auth: String,
    ): ApiResponse<TurnoPersonalResponse>

    @GET("attendance/me")
    suspend fun asistenciaPersonal(
        @Header("Authorization") auth: String,
        @Query("date") fecha: String? = null,
    ): ApiResponse<AsistenciaPersonalResponse>

    @GET("attendance")
    suspend fun asistenciaSucursal(
        @Header("Authorization") auth: String,
        @Query("date") fecha: String,
        @Query("subsidiary_id") sucursalId: Int?,
    ): ApiResponse<AsistenciaSucursalResponse>

    @POST("attendance")
    suspend fun registrarAsistenciaSucursal(
        @Header("Authorization") auth: String,
        @Body datos: RegistrarAsistenciaSucursalRequest,
    ): ApiResponse<RegistroAsistenciaSucursalResponse>

    @POST("attendance/exit")
    suspend fun registrarSalidasSucursal(
        @Header("Authorization") auth: String,
        @Body datos: RegistrarSalidasSucursalRequest,
    ): ApiResponse<RegistroAsistenciaSucursalResponse>

    @GET("schedule")
    suspend fun listarHorarios(
        @Header("Authorization") auth: String,
    ): ApiResponse<HorariosSucursalResponse>

    @POST("attendance/me")
    suspend fun registrarEntradaPersonal(
        @Header("Authorization") auth: String,
        @Body datos: JsonObject,
    ): ApiResponse<RegistroPersonalResponse>

    @POST("attendance/me/exit")
    suspend fun registrarSalidaPersonal(
        @Header("Authorization") auth: String,
        @Body datos: JsonObject,
    ): ApiResponse<RegistroPersonalResponse>

    @GET("capacitation")
    suspend fun catalogoCapacitaciones(
        @Header("Authorization") auth: String,
        @Query("subsidiary_id") sucursalId: Int? = null,
    ): ApiResponse<CapacitacionesEmpleadoResponse>

    @POST("capacitation")
    suspend fun crearCapacitacion(
        @Header("Authorization") auth: String,
        @Body capacitacion: CrearCapacitacionRequest,
    ): ApiResponse<CrearCapacitacionResponse>

    @GET("room")
    suspend fun listarSalas(@Header("Authorization") auth: String): ApiResponse<SalasResponse>

    @GET("coordinator")
    suspend fun listarCoordinadores(
        @Header("Authorization") auth: String,
        @Query("subsidiary_id") sucursalId: Int,
        @Query("offset") offset: Int,
    ): ApiResponse<CoordinadoresResponse>

    @GET("coordinator/{id}/incident")
    suspend fun listarIncidentesCoordinador(
        @Header("Authorization") auth: String,
        @Path("id") coordinadorId: Int,
        @Query("offset") offset: Int,
    ): ApiResponse<IncidenciasResponse>

    @GET("incident")
    suspend fun listarIncidencias(
        @Header("Authorization") auth: String,
    ): ApiResponse<IncidenciasResponse>

    @GET("incident/type")
    suspend fun listarTiposIncidencia(
        @Header("Authorization") auth: String,
    ): ApiResponse<TiposIncidenciaResponse>

    @POST("incident")
    suspend fun crearIncidencia(
        @Header("Authorization") auth: String,
        @Body incidencia: CrearIncidenciaRequest,
    ): ApiResponse<CrearIncidenciaResponse>

    @POST("room")
    suspend fun crearSala(
        @Header("Authorization") auth: String,
        @Body sala: CrearSalaRequest,
    ): ApiResponse<CrearSalaResponse>

    // Protegida: busca un usuario por su correo.
    //   200 -> el usuario ya existe
    //   404 -> no existe
    // RUTA PROPUESTA: si la API usa otra ruta para esto, solo cambien el texto de @GET.
    // Se pide Response<Unit> porque solo importa el código de respuesta, no el cuerpo.
    @GET("usuarios/{correo}")
    suspend fun buscarUsuario(
        @Header("Authorization") auth: String,
        @Path("correo") correo: String,
    ): Response<Unit>

    @GET("employee")
    suspend fun enlistarEmpleados(
        @Header("Authorization") auth: String,
        @Query("role_id") roleId: Int = 1,
        @Query("subsidiary_id") sucursalId: Int? = null,
        @Query("withPermissions") conPermisos: Boolean? = null,
        @Query("offset") offset: Int? = null,
    ): ApiResponse<EmployeesDataResponse>

    @PUT("employee/{id}/permissions")
    suspend fun actualizarPermisosCoordinador(
        @Header("Authorization") auth: String,
        @Path("id") coordinadorId: Int,
        @Body datos: ActualizarPermisosCoordinadorRequest,
    ): ApiResponse<PermisosCoordinadorResponse>

    // Reportes del Director
    @GET("subsidiary")
    suspend fun obtenerSucursales(
        @Header("Authorization") auth: String
    ): ApiResponse<mx.tec.app_sonrisas.data.model.SubsidiaryDataResponse>

    @GET("coverage")
    suspend fun obtenerCobertura(
        @Header("Authorization") auth: String
    ): ApiResponse<mx.tec.app_sonrisas.data.model.CoberturaDataResponse>

    @GET("report/turnover")
    suspend fun obtenerReporteRotacion(
        @Header("Authorization") auth: String,
        @Query("from") from: String,
        @Query("to") to: String,
        @Query("format") format: String = "json"
    ): ApiResponse<mx.tec.app_sonrisas.data.model.RotacionDataResponse>

    @GET("report/attendance")
    suspend fun obtenerReporteAsistencia(
        @Header("Authorization") auth: String,
        @Query("from") from: String,
        @Query("to") to: String,
        @Query("format") format: String = "json"
    ): ApiResponse<mx.tec.app_sonrisas.data.model.AsistenciaDataResponse>

    @GET("report")
    suspend fun obtenerReporteDiario(
        @Header("Authorization") auth: String,
        @Query("from") from: String,
        @Query("to") to: String,
        @Query("subsidiary_id") sucursalId: Int,
        @Query("format") format: String = "json"
    ): ApiResponse<ReporteDiarioDataResponse>

    @POST("sync")
    suspend fun sincronizarAsistencias(
        @Header("Authorization") auth: String,
        @Body body: SyncRequest
    ): ApiResponse<SyncDataResponse>
}

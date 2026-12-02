package mx.tec.app_sonrisas.data.remote
import mx.tec.app_sonrisas.data.model.AsistenciaBatchRequest
import mx.tec.app_sonrisas.data.model.EmployeesData
import mx.tec.app_sonrisas.data.model.LoginDataResponse
import mx.tec.app_sonrisas.data.model.LoginRequest
import mx.tec.app_sonrisas.data.model.PerfilData
import mx.tec.app_sonrisas.data.model.SchedulesData

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

// Las rutas de la API que usa la app.
interface ApiService {

    // Pública: correo + password -> token
    @POST("session")
    suspend fun login(@Body datos: LoginRequest): ApiResponse<LoginDataResponse>

    // Protegida: hay que mandar "Bearer <token>"
    @GET("session")
    suspend fun perfil(@Header("Authorization") auth: String): ApiResponse<PerfilData>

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
    suspend fun obtenerEmpleados(
        @Header("Authorization") auth: String,
    ): ApiResponse<EmployeesData>

    @GET("schedule")
    suspend fun obtenerHorarios(
        @Header("Authorization") auth: String,
    ): ApiResponse<SchedulesData>

    @POST("attendance")
    suspend fun registrarAsistencia(
        @Header("Authorization") auth: String,
        @Body datos: AsistenciaBatchRequest,
    ): Response<Unit>
}

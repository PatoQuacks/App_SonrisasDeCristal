# App Sonrisas De Cristal

App en Kotlin + Jetpack Compose con:

- **Comunicación con servidor** ([estancias-integracion](https://github.com/WebAxol/estancias-integration))): `POST /login` regresa un token JWT y con él se utilizan todos los endpoints dentro de `ApiService.kt`.
- **Barra inferior (bottom navigation)** con pantallas variadas en base al rol de usuario.
- **Menú lateral (navigation drawer)** con pantallas variadas en base al rol de usuario y opciones de perfil, configuracion y aviso de privacidad.
- **Barra superior** con el título de la pantalla actual y el botón ☰ para abrir el menú.

## 1. Versiones del proyecto

Todas están en `gradle/libs.versions.toml`: Kotlin 2.4.10, Navigation 2.9.8, Compose BOM, compileSdk/targetSdk 36 y minSdk 26. El permiso de Internet ya viene en el `AndroidManifest.xml`.

## 2. Login con la API

- La URL de la API está en `data/remote/RetrofitClient.kt` (`BASE_URL`).
- Usuarios de prueba: Revisar sección de Seguridad en documento final.
- Flujo: `LoginScreen` → `SesionViewModel.iniciarSesion()` → `AuthRepository` → `POST /login` (token) → `GET /perfil` con `Authorization: Bearer <token>`. Si todo sale bien, la app entra y **Perfil** muestra el correo y el rol.
- Errores: 401 muestra "Correo o contraseña incorrectos"; sin red, "No se pudo conectar con el servidor".
- El token vive **en DataStore**: al cerrar la app ,la sesión se mantiene al volver a ingresar a ella.
- **Cerrar sesión** (menú lateral) borra el token y regresa al login.
- Para ver las peticiones en Logcat, filtra con `tag~:okhttp`.

## 3. Estructura

```
mx.tec.app_sonrisas
├── MainActivity.kt              Arranca la app
├── navigation                   Funciones y clases necesarias para la navegacion de la aplicación
├── data
│   ├── local                    Base de datos SQLite utilizada para toma de asistencia sin internet
|   ├── location                 Verificacion para empleado al momento de querer tomar su asistencia
|   ├── model                    Clases utilizadas para mapeo de aplicacion con información del servidor y viceversa
|   ├── remote                   Manejo de conexión a API
│   └── repository               Repositorios para manejar información
└── ui
    ├── components               Componentes varias utilizados en toda la aplicación
    │   ├── BarraSuperior.kt     TopAppBar con botón ☰
    │   ├── BarraInferior.kt     Bottom navigation
    │   ├── MenuLateral.kt       Navigation drawer
    |   └── ... 
    ├── screens
    │   ├── LoginScreen.kt       Llama al SesionViewModel y muestra errores
    │   ├── PrincipalScreen.kt   Pantalla base
    │   ├── inferior/            Pantallas en barra inferior o dependientes de ellas
    │   ├── lateral/             Pantallas en menú lateral o dependientes de ellas
    |   ├── director/            Pantallas exclusivas de director
    |   └── empleado/            Pantallas exclusivas de empleado
    ├── viewmodel                Variedad de viewmodels utilizados en la aplicación
    └── theme                    Colores, tema y tipografía
```

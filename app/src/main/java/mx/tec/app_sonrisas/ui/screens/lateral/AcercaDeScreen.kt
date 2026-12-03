package mx.tec.app_sonrisas.ui.screens.lateral

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import mx.tec.app_sonrisas.navigation.Pantalla

@Composable
fun AcercaDeScreen() {
    val introduccionTexto = "FUNDACION ESTANCIAS INFANTILES SONRISAS DE CRISTAL, con domicilio para oír y recibir notificaciones, ubicado en la Ave. Fidel Velázquez Sánchez 115 de la Ciudad Industrial en DURANGO, Dgo., C.P. 34208 y/o calle Sur 261, Col. Mirador de García, García, Nuevo León, C.P. 66003, es responsable del tratamiento de sus datos personales. Este aviso cumple con los artículos 8, 10, 15, 16, y 18 de la Ley Federal de Protección de Datos Personales en Posesión de los Particulares (DOF 20/03/2025)."
    val datosRecopiladosTexto = "Su nombre completo. También recopilamos los siguientes datos sensibles: Estancia de trabajo, labor que ejerce en la estancia, y su horario de trabajo. Estos se tratan solo con su consentimiento expreso al momento de establecer un contrato laboral con FUNDACION ESTANCIAS INFANTILES SONRISAS DE CRISTAL."
    val usosTexto = "Para estas finalidades principales: Crear su cuenta, tener mejor registro del personal de la estancia, hacer toma de su asistencia, y llevar un registro a través del tiempo sobre su asistencia y la asistencia general de la estancia. Y para las siguientes finalidades secundarias: Asignar capacitaciones, y llevar un registro de posibles incidencias que se lleguen a tener con la estancia."
    val almacenTexto = "En una base de electrónica propiedad exclusiva de FUNDACION ESTANCIAS INFANTILES SONRISAS DE CRISTAL, con medidas de seguridad administrativas, técnicas y físicas para proteger sus datos personales."
    val compartidoTexto = "Con directivos, responsables y coordinadores de estancia de FUNDACION ESTANCIAS INFANTILES SONRISAS DE CRISTAL. No compartimos sus datos con nadie más sin su consentimiento, salvo en los casos que permite el art. 36."
    val tiempoConservacionTexto = "Mientras su cuenta esté activa. Al tener registrada la eliminación de su cuenta, sus datos son eliminados del sistema."
    val derechosARCOTexto = "Puede solicitar el acceso, la rectificación, la cancelación de sus datos u oponerse a su uso enviando su solicitud a sonrisasdecristal10@gmail.com y/o sonrisasdecristal@infinitummail.com o acudir a nuestras instalaciones. La solicitud debe incluir su nombre, un medio de contacto, una identificación, el derecho que desea ejercer y los datos de que se trata. Responderemos en un máximo de 20 días (art. 31)."
    val cambiosAvisoTexto = "Le informaremos de cualquier cambio a través de avisos directos en su estancia de trabajo. En caso de dejar de ejercer su oficio en FUNDACION ESTANCIAS INFANTILES SONRISAS DE CRISTAL, estos cambios también se comunicaran a través del portal de FUNDACION ESTANCIAS INFANTILES SONRISAS DE CRISTAL."
    val ultimoCambioTexto = "Última actualización: 27 de noviembre de 2026"

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(24.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Pantalla.AcercaDe.icono,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = Pantalla.AcercaDe.titulo,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = introduccionTexto,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SeccionAviso(
            titulo = "¿Qué datos recopilamos?",
            contenido = datosRecopiladosTexto,
        )
        SeccionAviso(
            titulo = "¿Para qué los usamos?",
            contenido = usosTexto,
        )
        SeccionAviso(
            titulo = "¿Dónde se almacenan?",
            contenido = almacenTexto,
        )
        SeccionAviso(
            titulo = "¿Con quién se comparten?",
            contenido = compartidoTexto,
        )
        SeccionAviso(
            titulo = "¿Cuánto tiempo los conservamos?",
            contenido = tiempoConservacionTexto,
        )
        SeccionAviso(
            titulo = "¿Cómo ejercer sus derechos ARCO?",
            contenido = derechosARCOTexto,
        )
        SeccionAviso(
            titulo = "Cambios al aviso.",
            contenido = cambiosAvisoTexto,
        )

        Spacer(Modifier.height(24.dp))
        Text(
            text = ultimoCambioTexto,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun SeccionAviso(titulo: String, contenido: String) {
    Spacer(Modifier.height(16.dp))
    Text(
        text = titulo,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.height(4.dp))
    Text(
        text = contenido,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

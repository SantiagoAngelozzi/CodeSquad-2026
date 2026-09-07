package com.example.tfi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.theme.*
import com.example.tfi.features.auth.ui.LoginScreen
import com.example.tfi.features.auth.ui.SplashScreen
import com.example.tfi.features.employees.ui.AddEmployeeScreen
import com.example.tfi.shared.components.CompanySpinner
import com.example.tfi.services.audio.SoundPlayer
import com.example.tfi.shared.components.CustomButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// =====================================================
// Flow de la app (Sprint 1 - Preparación Inicial):
//   1. SplashScreen  (animada, con sonido de inicio)
//   2. LoginScreen   (email + clave + acceso rápido)
//   3. HomeScreen    (placeholder por rol, con cierre de sesión)
//
// NavGraph completo pendiente (NavHost + rutas por rol).
// =====================================================

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SaboresTheme {
                AppFlow()
            }
        }
    }
}

/** Estado de navegación simplificado mientras NavGraph está en desarrollo. */
private sealed class Pantalla {
    object Splash : Pantalla()
    object Login : Pantalla()
    data class Home(val perfil: Perfil) : Pantalla()
    data class AgregarEmpleado(val perfil: Perfil) : Pantalla()
}

@Composable
private fun AppFlow() {
    var pantalla by remember { mutableStateOf<Pantalla>(Pantalla.Splash) }
    var cargandoAgregarEmpleado by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    CompanySpinner(
        visible = cargandoAgregarEmpleado,
        mensaje = "Abriendo agregar empleado...",
        onDismissRequest = {}
    )

    when (val p = pantalla) {
        is Pantalla.Splash -> SplashScreen(
            onSplashFinished = { pantalla = Pantalla.Login }
        )

        is Pantalla.Login -> LoginScreen(
            onLoginExitoso = { perfil -> pantalla = Pantalla.Home(perfil) }
        )

        is Pantalla.Home -> HomePlaceholder(
            perfil = p.perfil,
            onAgregarEmpleado = {
                cargandoAgregarEmpleado = true
                scope.launch {
                    delay(450)
                    cargandoAgregarEmpleado = false
                    pantalla = Pantalla.AgregarEmpleado(p.perfil)
                }
            },
            onCerrarSesion = { pantalla = Pantalla.Login }
        )

        is Pantalla.AgregarEmpleado -> AddEmployeeScreen(
            onVolver = { pantalla = Pantalla.Home(p.perfil) }
        )
    }
}

/**
 * Pantalla de bienvenida provisional por rol.
 * Será reemplazada por el NavGraph real cuando se implementen los puntos funcionales.
 */
@Composable
private fun HomePlaceholder(
    perfil: Perfil,
    onAgregarEmpleado: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    val context = LocalContext.current

    val (iconoRes, descripcion) = when (perfil.rol) {
        "dueno"              -> R.drawable.dueno to "Podés gestionar empleados, mesas, ver reportes y aprobar clientes."
        "supervisor"         -> R.drawable.supervisor to "Podés supervisar operaciones, aprobar clientes y gestionar mesas."
        "metre"              -> R.drawable.metre to "Gestionás la lista de espera y asignás mesas a los clientes."
        "mozo"               -> R.drawable.mozo to "Confirmás y entregás pedidos, respondés consultas de clientes."
        "cocinero"           -> R.drawable.cocinero to "Recibís los pedidos de cocina y avisás cuando están listos."
        "cantinero"          -> R.drawable.cantinero to "Recibís los pedidos de bar y avisás cuando están listos."
        "cliente_registrado" -> R.drawable.cliente to "Podés ver el menú, hacer pedidos y acceder a los juegos."
        "cliente_anonimo"    -> R.drawable.cliente to "Podés ver el menú y acceder a encuestas previas."
        else                 -> R.drawable.cliente to "Perfil no reconocido."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .padding(28.dp)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Spacer(Modifier.height(40.dp))

        Icon(
            painter = painterResource(id = iconoRes),
            contentDescription = "Icono de rol",
            modifier = Modifier.size(56.dp),
            tint = MarronOscuro
        )

        Text(
            text = "¡Bienvenido/a!",
            color = NaranjaTermacota,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Text(
            text = perfil.nombreCompleto,
            color = MarronOscuro,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = SuperficieCarta,
            shadowElevation = 3.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EtiquetaDato(clave = "Rol", valor = perfil.rol.replace("_", " ").uppercase())
                EtiquetaDato(clave = "Email", valor = perfil.email)
                if (perfil.dni != null) EtiquetaDato(clave = "DNI", valor = perfil.dni)
            }
        }

        HorizontalDivider(color = BeigeTostado)

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = SuperficieCarta,
            shadowElevation = 2.dp
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Módulo disponible",
                    color = TextoSecundario,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = descripcion,
                    color = MarronOscuro,
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "⚙ Pantallas en construcción (Sprint 1)",
                    color = TextoSecundario.copy(alpha = 0.7f),
                    fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.weight(1f))

        if (perfil.rol == "dueno" || perfil.rol == "supervisor") {
            CustomButton(
                texto = "Agregar empleado",
                modifier = Modifier.fillMaxWidth(),
                onClick = onAgregarEmpleado
            )
            Spacer(Modifier.height(8.dp))
        }

        CustomButton(
            texto = "🚪 Cerrar sesión",
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                SoundPlayer.playLogoutSound(context)
                onCerrarSesion()
            }
        )
    }
}

@Composable
private fun EtiquetaDato(clave: String, valor: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = clave,
            color = TextoSecundario,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = valor,
            color = MarronOscuro,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
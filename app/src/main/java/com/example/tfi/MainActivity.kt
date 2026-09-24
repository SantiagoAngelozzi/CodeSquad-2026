package com.example.tfi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.theme.*
import com.example.tfi.features.auth.ui.LoginScreen
import com.example.tfi.features.auth.ui.SplashScreen
import com.example.tfi.features.client_register.ui.ClientApprovalScreen
import com.example.tfi.features.client_register.ui.ClientRegisterScreen
import com.example.tfi.features.dishes.ui.MenuDishesListScreen
import com.example.tfi.features.drinks.ui.MenuDrinksListScreen
import com.example.tfi.features.employees.ui.AddEmployeeScreen
import com.example.tfi.features.tables.ui.AddTableScreen
import com.example.tfi.features.tables.ui.TablesListScreen
import com.example.tfi.shared.components.CompanySpinner
import com.example.tfi.services.audio.SoundPlayer
import com.example.tfi.shared.components.CustomButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// =====================================================
// Flow de la app (Sprint 1 — Correcciones):
//   1. SplashScreen   (animada, identidad de marca)
//   2. LoginScreen    (validaciones + acceso rápido)
//   3. HomeScreen     (por rol, sin pantallas vacías)
//   4. AltaProducto   (plato/bebida con 3 fotos oblig.)
//   5. ListaProductos (listado de platos o bebidas)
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

private sealed class Pantalla {
    object Splash : Pantalla()
    object Login : Pantalla()
    object RegistroCliente : Pantalla()
    data class Home(val perfil: Perfil) : Pantalla()
    data class AltaProducto(val tipo: String, val perfil: Perfil) : Pantalla()
    data class ListaProductos(val tipo: String, val perfil: Perfil) : Pantalla()
    data class AgregarEmpleado(val perfil: Perfil) : Pantalla()
    data class AprobarClientes(val perfil: Perfil) : Pantalla()
    data class AltaMesa(val perfil: Perfil) : Pantalla()
    data class ListaMesas(val perfil: Perfil) : Pantalla()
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

    val puedeVolverAtras = pantalla !is Pantalla.Splash && pantalla !is Pantalla.Login
    BackHandler(enabled = puedeVolverAtras) {
        when (val p = pantalla) {
            is Pantalla.Home -> pantalla = Pantalla.Login
            is Pantalla.RegistroCliente -> pantalla = Pantalla.Login
            is Pantalla.AltaProducto -> pantalla = Pantalla.Home(p.perfil)
            is Pantalla.ListaProductos -> pantalla = Pantalla.Home(p.perfil)
            is Pantalla.AgregarEmpleado -> pantalla = Pantalla.Home(p.perfil)
            is Pantalla.AprobarClientes -> pantalla = Pantalla.Home(p.perfil)
            is Pantalla.AltaMesa -> pantalla = Pantalla.Home(p.perfil)
            is Pantalla.ListaMesas -> pantalla = Pantalla.Home(p.perfil)
            else -> Unit
        }
    }

    when (val p = pantalla) {
        is Pantalla.Splash -> SplashScreen(
            onSplashFinished = { pantalla = Pantalla.Login }
        )

        is Pantalla.Login -> LoginScreen(
            onLoginExitoso = { perfil -> pantalla = Pantalla.Home(perfil) },
            onIrARegistroCliente = { pantalla = Pantalla.RegistroCliente }
        )

        is Pantalla.RegistroCliente -> ClientRegisterScreen(
            onVolver = { pantalla = Pantalla.Login }
        )

        is Pantalla.Home -> HomePlaceholder(
            perfil = p.perfil,
            onCerrarSesion = { pantalla = Pantalla.Login },
            onNavigateToAlta = { tipo -> pantalla = Pantalla.AltaProducto(tipo, p.perfil) },
            onNavigateToLista = { tipo -> pantalla = Pantalla.ListaProductos(tipo, p.perfil) },
            onAgregarEmpleado = {
                cargandoAgregarEmpleado = true
                scope.launch {
                    delay(450)
                    cargandoAgregarEmpleado = false
                    pantalla = Pantalla.AgregarEmpleado(p.perfil)
                }
            },
            onAprobarClientes = { pantalla = Pantalla.AprobarClientes(p.perfil) },
            onAltaMesa = { pantalla = Pantalla.AltaMesa(p.perfil) },
            onVerMesas = { pantalla = Pantalla.ListaMesas(p.perfil) }
        )

        is Pantalla.AltaProducto -> com.example.tfi.features.product_register.ui.ProductFormScreen(
            tipoProducto = p.tipo,
            onVolver = { pantalla = Pantalla.Home(p.perfil) }
        )

        is Pantalla.ListaProductos -> when (p.tipo) {
            "plato" -> MenuDishesListScreen(
                onVolver = { pantalla = Pantalla.Home(p.perfil) }
            )
            "bebida" -> MenuDrinksListScreen(
                onVolver = { pantalla = Pantalla.Home(p.perfil) }
            )
            else -> pantalla = Pantalla.Home(p.perfil)
        }

        is Pantalla.AgregarEmpleado -> AddEmployeeScreen(
            onVolver = { pantalla = Pantalla.Home(p.perfil) }
        )

        is Pantalla.AprobarClientes -> ClientApprovalScreen(
            onVolver = { pantalla = Pantalla.Home(p.perfil) }
        )

        is Pantalla.AltaMesa -> AddTableScreen(
            onVolver = { pantalla = Pantalla.Home(p.perfil) }
        )

        is Pantalla.ListaMesas -> TablesListScreen(
            onVolver = { pantalla = Pantalla.Home(p.perfil) }
        )
    }
}

/**
 * Pantalla de bienvenida provisional por rol.
 * Muestra logo, info compacta del perfil y acciones disponibles.
 */
@Composable
private fun HomePlaceholder(
    perfil: Perfil,
    onCerrarSesion: () -> Unit,
    onNavigateToAlta: (String) -> Unit,
    onNavigateToLista: (String) -> Unit,
    onAgregarEmpleado: () -> Unit,
    onAprobarClientes: () -> Unit,
    onAltaMesa: () -> Unit,
    onVerMesas: () -> Unit
) {
    val context = LocalContext.current

    val (iconoRes, descripcion) = when (perfil.rol) {
        "dueno"              -> R.drawable.dueno to "Podés gestionar empleados, mesas, ver reportes y aprobar clientes."
        "supervisor"         -> R.drawable.supervisor to "Podés supervisar operaciones, aprobar clientes y gestionar mesas."
        "metre"              -> R.drawable.metre to "Gestionás la lista de espera y asignás mesas a los clientes."
        "mozo"               -> R.drawable.mozo to "Confirmás y entregás pedidos, respondés consultas de clientes."
        "cocinero"           -> R.drawable.cocinero to "Gestionás el alta de platos y recibís pedidos de cocina."
        "cantinero"          -> R.drawable.cantinero to "Gestionás el alta de bebidas y recibís pedidos de bar."
        "cliente_registrado" -> R.drawable.cliente to "Podés ver el menú, hacer pedidos y acceder a los juegos."
        "cliente_anonimo"    -> R.drawable.cliente to "Podés ver el menú y acceder a encuestas previas."
        else                 -> R.drawable.cliente to "Perfil no reconocido."
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp)
        ) {
        // --- Cabecera: logo + bienvenida ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo),
                contentDescription = "Logo Sabores",
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Crop
            )
            Column {
                Text(
                    text = "¡Bienvenido/a!",
                    color = NaranjaTermacota,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = perfil.nombreCompleto,
                    color = MarronOscuro,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // --- Card de perfil compacta ---
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = SuperficieCartaOscura,
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    painter = painterResource(id = iconoRes),
                    contentDescription = "Icono de rol",
                    modifier = Modifier.size(48.dp),
                    tint = MarronOscuro
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = perfil.rolDisplayUppercase,
                        color = NaranjaTermacota,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = perfil.email,
                        color = TextoSecundario,
                        fontSize = 14.sp
                    )
                    if (perfil.dni != null) {
                        Text(
                            text = "DNI: ${perfil.dni}",
                            color = TextoSecundario,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        // --- Descripción de módulo disponible ---
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = SuperficieCarta,
            shadowElevation = 2.dp
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Módulo disponible",
                    color = TextoSecundario,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = descripcion,
                    color = MarronOscuro,
                    fontSize = 15.sp
                )
            }
        }

        HorizontalDivider(color = BeigeTostado)

        // --- Acciones por rol ---
        when (perfil.rol) {
            "cocinero" -> {
                CustomButton(
                    texto = "Ver carta de Platos",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigateToLista("plato") }
                )
                CustomButton(
                    texto = "Dar de alta Plato",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigateToAlta("plato") }
                )
            }
            "cantinero" -> {
                CustomButton(
                    texto = "Ver carta de Bebidas",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigateToLista("bebida") }
                )
                CustomButton(
                    texto = "Dar de alta Bebida",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigateToAlta("bebida") }
                )
            }
            "dueno", "supervisor" -> {
                // Tienen sus acciones principales directamente debajo
            }
            else -> {
                // Para otros roles: placeholder visual sin pantalla vacía
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = SuperficieCarta,
                    shadowElevation = 1.dp
                ) {
                    Text(
                        text = "⚙ Pantallas de este rol en construcción (Sprint 2)",
                        color = TextoSecundario.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        HorizontalDivider(color = BeigeTostado.copy(alpha = 0.5f))

        if (perfil.rol == "dueno" || perfil.rol == "supervisor") {
            CustomButton(
                texto = "Agregar empleado",
                modifier = Modifier.fillMaxWidth(),
                onClick = onAgregarEmpleado
            )
            Spacer(Modifier.height(8.dp))
            CustomButton(
                texto = "Aprobar clientes",
                modifier = Modifier.fillMaxWidth(),
                onClick = onAprobarClientes
            )
            Spacer(Modifier.height(8.dp))
            CustomButton(
                texto = "Dar de alta Mesa",
                modifier = Modifier.fillMaxWidth(),
                onClick = onAltaMesa
            )
            Spacer(Modifier.height(8.dp))
            CustomButton(
                texto = "Ver Mesas",
                modifier = Modifier.fillMaxWidth(),
                onClick = onVerMesas
            )
            Spacer(Modifier.height(8.dp))
        }

        CustomButton(
            texto = "Cerrar sesión",
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                SoundPlayer.playLogoutSound(context)
                onCerrarSesion()
            }
        )
        } // fin Column interna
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
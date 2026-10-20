package com.example.tfi

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tfi.core.data.SessionManager
import com.example.tfi.core.data.model.ListaEspera
import com.example.tfi.core.data.model.Mesa
import com.example.tfi.core.data.model.Pedido
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.data.repository.JuegosRepository
import com.example.tfi.core.data.repository.MesaRepository
import com.example.tfi.core.data.repository.PedidoRepository
import com.example.tfi.core.data.repository.WaitlistRepository
import com.example.tfi.core.theme.*
import com.example.tfi.features.auth.ui.LoginScreen
import com.example.tfi.features.auth.ui.SplashScreen
import com.example.tfi.features.chat.ui.ChatScreen
import com.example.tfi.features.client_register.ui.ClientApprovalScreen
import com.example.tfi.features.client_register.ui.ClientRegisterScreen
import com.example.tfi.features.dishes.ui.MenuDishesListScreen
import com.example.tfi.features.drinks.ui.MenuDrinksListScreen
import com.example.tfi.features.employees.ui.AddEmployeeScreen
import com.example.tfi.features.orders.ui.OrderEditScreen
import com.example.tfi.features.orders.ui.OrderStatusScreen
import com.example.tfi.features.orders.ui.SectorOrdersScreen
import com.example.tfi.features.orders.ui.TableOrderMenuScreen
import com.example.tfi.features.orders.ui.WaiterOrdersScreen
import com.example.tfi.features.tables.ui.AddTableScreen
import com.example.tfi.features.tables.ui.TablesListScreen
import com.example.tfi.features.waitlist.ui.WaitlistConfirmTableScreen
import com.example.tfi.features.waitlist.ui.WaitlistJoinScreen
import com.example.tfi.features.waitlist.ui.WaitlistManageScreen
import com.example.tfi.services.audio.SoundPlayer
import com.example.tfi.shared.components.*
import com.example.tfi.shared.services.AppNotificationService
import com.example.tfi.shared.services.NotificationService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// =====================================================
// Flow de la app (Sprint 3 — Puntos 5 al 13)
// =====================================================

class MainActivity : ComponentActivity() {

    private val notifIntentState = MutableStateFlow<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationService.init(this)
        SessionManager.init(this)

        // Solicitud explícita del permiso en runtime para que las notificaciones se muestren en la barra superior (Android 13+)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

        try {
            androidx.core.content.ContextCompat.startForegroundService(this, Intent(this, AppNotificationService::class.java))
        } catch (e: Exception) {
            android.util.Log.w("MainActivity", "No se pudo iniciar servicio de notificaciones: ${e.message}")
        }
        notifIntentState.value = intent

        setContent {
            SaboresTheme {
                AppFlow(notifIntentFlow = notifIntentState.asStateFlow())
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101 && grantResults.isNotEmpty() && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            // Emite notificación de bienvenida en la barra superior apenas el usuario concede el permiso
            NotificationService.notificarPrueba(this)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        notifIntentState.value = intent
    }
}

private sealed class Pantalla {
    object Splash : Pantalla()
    object Login : Pantalla()
    data class RegistroCliente(val perfilVolver: Perfil? = null) : Pantalla()
    data class Home(val perfil: Perfil) : Pantalla()
    data class AltaProducto(val tipo: String, val perfil: Perfil) : Pantalla()
    data class ListaProductos(val tipo: String, val perfil: Perfil) : Pantalla()
    data class AgregarEmpleado(val perfil: Perfil) : Pantalla()
    data class AprobarClientes(val perfil: Perfil) : Pantalla()
    data class AltaMesa(val perfil: Perfil) : Pantalla()
    data class ListaMesas(val perfil: Perfil) : Pantalla()

    // --- Nuevas pantallas Sprint 3 ---
    data class WaitlistJoin(val perfil: Perfil? = null) : Pantalla()
    data class WaitlistManage(val perfil: Perfil) : Pantalla()
    data class WaitlistConfirmTable(val entrada: ListaEspera, val perfil: Perfil) : Pantalla()
    data class TableOrderMenu(val mesa: Mesa, val perfil: Perfil) : Pantalla()
    data class OrderStatus(val mesa: Mesa, val perfil: Perfil) : Pantalla()
    data class ChatMesa(val mesa: Mesa, val perfil: Perfil, val desdeHome: Boolean = false) : Pantalla()
    data class WaiterOrders(val perfil: Perfil, val tabInicial: Int = 0) : Pantalla()
    data class OrderEdit(val pedido: Pedido, val perfil: Perfil) : Pantalla()
    data class SectorOrders(val rol: String, val perfil: Perfil) : Pantalla()
    data class Juegos(val perfil: Perfil) : Pantalla()
    data class JuegoWordle(val perfil: Perfil) : Pantalla()
    data class JuegoMemoria(val perfil: Perfil) : Pantalla()
    data class JuegoTrivia(val perfil: Perfil) : Pantalla()
    data class Encuesta(val mesa: Mesa, val perfil: Perfil) : Pantalla()
    data class ResultadosEncuesta(val mesa: Mesa, val perfil: Perfil) : Pantalla()
    data class Cuenta(val mesa: Mesa, val perfil: Perfil) : Pantalla()
}

@Composable
private fun AppFlow(
    notifIntentFlow: StateFlow<Intent?> = MutableStateFlow(null)
) {
    val context = LocalContext.current
    var pantalla by remember { mutableStateOf<Pantalla>(Pantalla.Splash) }
    var cargandoAgregarEmpleado by remember { mutableStateOf(false) }
    var escaneandoQrMesaParaPerfil by remember { mutableStateOf<Perfil?>(null) }
    var dialogoErrorMesa by remember { mutableStateOf<String?>(null) }
    var dialogoMesaConsulta by remember { mutableStateOf<Pair<Mesa, Pair<Perfil, String>>?>(null) }
    val scope = rememberCoroutineScope()

    val notifIntent by notifIntentFlow.collectAsState()

    // Reacciona a toques en las notificaciones push para redirigir a la pantalla destino
    LaunchedEffect(notifIntent) {
        val intentActual = notifIntent ?: return@LaunchedEffect
        val destino = intentActual.getStringExtra("NOTIF_PANTALLA") ?: return@LaunchedEffect
        val extraId = intentActual.getStringExtra("NOTIF_EXTRA_ID")
        val extraNumero = intentActual.getIntExtra("NOTIF_EXTRA_NUMERO", -1)
        val perfil = SessionManager.usuario

        when (destino) {
            "APROBACION_CLIENTES" -> {
                if (perfil != null && (perfil.rol == "dueno" || perfil.rol == "supervisor")) {
                    pantalla = Pantalla.AprobarClientes(perfil)
                }
            }
            "LISTA_ESPERA" -> {
                if (perfil != null && perfil.rol == "metre") {
                    pantalla = Pantalla.WaitlistManage(perfil)
                }
            }
            "COMANDAS_MOZO" -> {
                if (perfil != null && perfil.rol == "mozo") {
                    pantalla = Pantalla.WaiterOrders(perfil)
                }
            }
            "CUENTAS_MOZO" -> {
                if (perfil != null && perfil.rol == "mozo") {
                    pantalla = Pantalla.WaiterOrders(perfil, tabInicial = 2)
                }
            }
            "COMANDAS_SECTOR" -> {
                if (perfil != null && (perfil.rol == "cocinero" || perfil.rol == "cantinero")) {
                    pantalla = Pantalla.SectorOrders(perfil.rol, perfil)
                }
            }
            "CHAT" -> {
                if (perfil != null && !extraId.isNullOrBlank()) {
                    scope.launch {
                        val real = MesaRepository.getPorId(extraId)
                        val num = real?.numero ?: if (extraNumero > 0) extraNumero else 1
                        val mesaObj = real ?: Mesa(
                            id = extraId,
                            numero = num,
                            cantidadComensales = 4,
                            tipo = "estandar",
                            disponibilidad = "ocupada",
                            codigoQr = "MESA:$num",
                            fotoUrl = ""
                        )
                        pantalla = Pantalla.ChatMesa(mesaObj, perfil, desdeHome = true)
                    }
                }
            }
            "MESA_ASIGNADA" -> {
                if (perfil != null) {
                    scope.launch {
                        val entradaActiva = WaitlistRepository.getEntradaActiva(perfil.id, perfil.nombreCompleto)
                        if (entradaActiva != null) {
                            pantalla = Pantalla.WaitlistConfirmTable(entradaActiva, perfil)
                        } else {
                            pantalla = Pantalla.Home(perfil)
                        }
                    }
                }
            }
            "ESTADO_PEDIDO", "EDITAR_PEDIDO" -> {
                if (perfil != null) {
                    val mesaId = SessionManager.mesaAsignadaId
                    if (!mesaId.isNullOrBlank()) {
                        val num = SessionManager.numeroMesaAsignada ?: if (extraNumero > 0) extraNumero else 1
                        val mesaObj = Mesa(
                            id = mesaId,
                            numero = num,
                            cantidadComensales = 4,
                            tipo = "estandar",
                            disponibilidad = "ocupada",
                            codigoQr = "MESA:$num",
                            fotoUrl = ""
                        )
                        if (destino == "EDITAR_PEDIDO") {
                            scope.launch {
                                val ultimo = PedidoRepository.getUltimoPedidoMesa(mesaId)
                                if (ultimo != null && ultimo.estado == "rechazado") {
                                    pantalla = Pantalla.OrderEdit(ultimo, perfil)
                                } else {
                                    pantalla = Pantalla.OrderStatus(mesaObj, perfil)
                                }
                            }
                        } else {
                            pantalla = Pantalla.OrderStatus(mesaObj, perfil)
                        }
                    }
                }
            }
        }
    }

    CompanySpinner(
        visible = cargandoAgregarEmpleado,
        mensaje = "Abriendo agregar empleado...",
        onDismissRequest = {}
    )

    CustomDialog(
        visible = dialogoErrorMesa != null,
        tipo = TipoDialogo.ERROR,
        titulo = "Código QR de Mesa",
        mensaje = dialogoErrorMesa.orEmpty(),
        onAceptar = { dialogoErrorMesa = null }
    )

    CustomDialog(
        visible = dialogoMesaConsulta != null,
        tipo = TipoDialogo.INFORMACION,
        titulo = "Mesa N° ${dialogoMesaConsulta?.first?.numero ?: ""}",
        mensaje = dialogoMesaConsulta?.second?.second.orEmpty(),
        textBotonOk = "Ver Carta",
        textBotonCancel = "Volver",
        onAceptar = {
            val item = dialogoMesaConsulta
            dialogoMesaConsulta = null
            if (item != null) {
                pantalla = Pantalla.TableOrderMenu(item.first, item.second.first)
            }
        },
        onCancelar = { dialogoMesaConsulta = null }
    )

    // Modal de escaneo de QR de mesa para ingresar a la carta
    if (escaneandoQrMesaParaPerfil != null) {
        val perfilActual = escaneandoQrMesaParaPerfil!!
        DniQrScannerModal(
            mode = ScanMode.QR,
            onResult = { resultado ->
                escaneandoQrMesaParaPerfil = null
                if (resultado is ScanResult.QrText) {
                    scope.launch {
                        val mesa = MesaRepository.getPorQr(resultado.content)
                        if (mesa == null) {
                            dialogoErrorMesa = "No se encontró una mesa correspondiente a ese código QR."
                            return@launch
                        }

                        // Validación requerida (Punto 10):
                        val esCliente = perfilActual.rol == "cliente_registrado" || perfilActual.rol == "cliente_anonimo"
                        if (esCliente) {
                            // 1. Si el cliente ya tiene esta misma mesa confirmada en su sesión activa, entra directo
                            if (SessionManager.mesaAsignadaId == mesa.id) {
                                pantalla = Pantalla.TableOrderMenu(mesa, perfilActual)
                                return@launch
                            }

                            // 2. Si el comensal ya está vinculado a otra mesa distinta
                            val mesaPrevia = SessionManager.mesaAsignadaId
                            if (mesaPrevia != null && mesaPrevia != mesa.id) {
                                val numPrevia = SessionManager.numeroMesaAsignada ?: mesaPrevia
                                com.example.tfi.shared.utils.VibrationHelper.vibrarError(context)
                                dialogoErrorMesa = "Ya tenés una mesa asignada: Actualmente tu estadía está activa en la Mesa N° $numPrevia. No podés vincularte a la Mesa N° ${mesa.numero}."
                                return@launch
                            }

                            // 3. Buscar la entrada activa en lista de espera del comensal
                            var entrada = WaitlistRepository.getEntradaActiva(
                                perfilId = perfilActual.id,
                                nombre = perfilActual.nombreCompleto
                            )
                            if (entrada == null && perfilActual.nombres.isNotBlank()) {
                                entrada = WaitlistRepository.getEntradaActiva(
                                    perfilId = null,
                                    nombre = perfilActual.nombres
                                )
                            }

                            val ocupanteActual = WaitlistRepository.getClientePorMesa(mesa.id)
                            if (entrada == null && ocupanteActual != null) {
                                val coincide = (ocupanteActual.perfilId != null && ocupanteActual.perfilId == perfilActual.id) ||
                                        ocupanteActual.id == perfilActual.id ||
                                        ocupanteActual.nombre.equals(perfilActual.nombreCompleto, ignoreCase = true) ||
                                        ocupanteActual.nombre.equals(perfilActual.nombres, ignoreCase = true)
                                if (coincide) {
                                    entrada = ocupanteActual
                                }
                            }

                            if (entrada == null) {
                                com.example.tfi.shared.utils.VibrationHelper.vibrarError(context)
                                dialogoErrorMesa = if (mesa.estaLibre) {
                                    "La Mesa N° ${mesa.numero} está libre. Para sentarte, primero anotate en la lista de espera y aguardá a que el Mètre te la asigne."
                                } else {
                                    "Acceso no permitido: No podés tomar una mesa sin estar previamente en la lista de espera. Primero debés anotarte en la lista y aguardar a que el Mètre te asigne una mesa."
                                }
                                return@launch
                            }
                            if (entrada.estado == "esperando" || entrada.mesaId.isNullOrBlank()) {
                                com.example.tfi.shared.utils.VibrationHelper.vibrarError(context)
                                dialogoErrorMesa = "Aguardando asignación: Estás en la lista de espera, pero el Mètre aún no te asignó una mesa. Por favor esperá la asignación para poder sentarte."
                                return@launch
                            }
                            if (entrada.mesaId != mesa.id) {
                                val mesaAsignada = MesaRepository.getPorId(entrada.mesaId)
                                val numAsig = mesaAsignada?.numero ?: entrada.mesaId
                                com.example.tfi.shared.utils.VibrationHelper.vibrarError(context)
                                dialogoErrorMesa = "Mesa equivocada: Esta no es tu mesa asignada. El Mètre te asignó la Mesa N° $numAsig. Por favor acercate a tu mesa."
                                return@launch
                            }

                            // 4. Si la mesa está atendida/ocupada por OTRO comensal distinto
                            if (ocupanteActual != null && ocupanteActual.id != entrada.id && ocupanteActual.estado == "atendida") {
                                com.example.tfi.shared.utils.VibrationHelper.vibrarError(context)
                                dialogoErrorMesa = "Mesa ocupada: La Mesa N° ${mesa.numero} ya está ocupada por otro comensal (${ocupanteActual.nombre})."
                                return@launch
                            }

                            // Si coincide: marcar atendida, mesa ocupada y guardar sesión
                            WaitlistRepository.marcarAtendida(entrada.id)
                            MesaRepository.actualizarDisponibilidad(mesa.id, com.example.tfi.core.data.model.EstadoMesa.OCUPADA.value)
                            SessionManager.guardarMesaAsignada(mesa.id, mesa.numero)
                            com.example.tfi.shared.utils.VibrationHelper.vibrarExito(context)
                        }

                        pantalla = Pantalla.TableOrderMenu(mesa, perfilActual)
                    }
                } else {
                    dialogoErrorMesa = "No se reconoció el código QR escaneado."
                }
            },
            onDismiss = { escaneandoQrMesaParaPerfil = null }
        )
    }

    val puedeVolverAtras = pantalla !is Pantalla.Splash && pantalla !is Pantalla.Login
    BackHandler(enabled = puedeVolverAtras) {
        when (val p = pantalla) {
            is Pantalla.Home -> pantalla = Pantalla.Login
            is Pantalla.RegistroCliente -> pantalla = if (p.perfilVolver != null) Pantalla.Home(p.perfilVolver) else Pantalla.Login
            is Pantalla.AltaProducto -> pantalla = Pantalla.Home(p.perfil)
            is Pantalla.ListaProductos -> pantalla = Pantalla.Home(p.perfil)
            is Pantalla.AgregarEmpleado -> pantalla = Pantalla.Home(p.perfil)
            is Pantalla.AprobarClientes -> pantalla = Pantalla.Home(p.perfil)
            is Pantalla.AltaMesa -> pantalla = Pantalla.Home(p.perfil)
            is Pantalla.ListaMesas -> pantalla = Pantalla.Home(p.perfil)
            is Pantalla.WaitlistJoin -> pantalla = if (p.perfil != null) Pantalla.Home(p.perfil) else Pantalla.Login
            is Pantalla.WaitlistManage -> pantalla = Pantalla.Home(p.perfil)
            is Pantalla.WaitlistConfirmTable -> pantalla = Pantalla.Home(p.perfil)
            is Pantalla.TableOrderMenu -> pantalla = Pantalla.Home(p.perfil)
            is Pantalla.OrderStatus -> pantalla = Pantalla.Home(p.perfil)
            is Pantalla.ChatMesa -> pantalla = if (p.desdeHome) {
                Pantalla.Home(p.perfil)
            } else if (p.perfil.rol == "cliente_registrado" || p.perfil.rol == "cliente_anonimo") {
                Pantalla.TableOrderMenu(p.mesa, p.perfil)
            } else if (p.perfil.rol == "mozo") {
                Pantalla.WaiterOrders(p.perfil)
            } else {
                Pantalla.Home(p.perfil)
            }
            is Pantalla.WaiterOrders -> pantalla = Pantalla.Home(p.perfil)
            is Pantalla.OrderEdit -> pantalla = Pantalla.Home(p.perfil)
            is Pantalla.SectorOrders -> pantalla = Pantalla.Home(p.perfil)
            is Pantalla.Juegos -> pantalla = Pantalla.Home(p.perfil)
            is Pantalla.JuegoWordle -> pantalla = Pantalla.Juegos(p.perfil)
            is Pantalla.JuegoMemoria -> pantalla = Pantalla.Juegos(p.perfil)
            is Pantalla.JuegoTrivia -> pantalla = Pantalla.Juegos(p.perfil)
            is Pantalla.Encuesta -> pantalla = Pantalla.OrderStatus(p.mesa, p.perfil)
            is Pantalla.ResultadosEncuesta -> pantalla = Pantalla.OrderStatus(p.mesa, p.perfil)
            is Pantalla.Cuenta -> pantalla = Pantalla.OrderStatus(p.mesa, p.perfil)
            else -> Unit
        }
    }

    when (val p = pantalla) {
        is Pantalla.Splash -> SplashScreen(
            onSplashFinished = { pantalla = Pantalla.Login }
        )

        is Pantalla.Login -> LoginScreen(
            onLoginExitoso = { perfil -> pantalla = Pantalla.Home(perfil) },
            onIrARegistroCliente = { pantalla = Pantalla.RegistroCliente(null) },
            onIrAClienteAnonimo = {
                com.example.tfi.core.data.SessionManager.cerrarSesion()
                pantalla = Pantalla.WaitlistJoin(null)
            }
        )

        is Pantalla.RegistroCliente -> ClientRegisterScreen(
            onVolver = {
                pantalla = if (p.perfilVolver != null) Pantalla.Home(p.perfilVolver) else Pantalla.Login
            }
        )

        is Pantalla.Home -> HomePlaceholder(
            perfil = p.perfil,
            onCerrarSesion = {
                com.example.tfi.core.data.SessionManager.cerrarSesion()
                pantalla = Pantalla.Login
            },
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
            onVerMesas = { pantalla = Pantalla.ListaMesas(p.perfil) },
            onVerListaEspera = { pantalla = Pantalla.WaitlistManage(p.perfil) },
            onVerComandasMozo = { pantalla = Pantalla.WaiterOrders(p.perfil) },
            onIngresoEspera = { pantalla = Pantalla.WaitlistJoin(p.perfil) },
            onEscanearMesa = { escaneandoQrMesaParaPerfil = p.perfil },
            onVerComandasSector = { rol -> pantalla = Pantalla.SectorOrders(rol, p.perfil) },
            onAbrirChatMozo = { mesa -> pantalla = Pantalla.ChatMesa(mesa, p.perfil, desdeHome = true) },
            onRegistrarCliente = { pantalla = Pantalla.RegistroCliente(p.perfil) },
            onVerEstadoPedido = { mesa -> pantalla = Pantalla.OrderStatus(mesa, p.perfil) },
            onModificarComanda = { pedido -> pantalla = Pantalla.OrderEdit(pedido, p.perfil) },
            onVerJuegos = { pantalla = Pantalla.Juegos(p.perfil) }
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
            onVolver = { pantalla = Pantalla.Home(p.perfil) },
            onDarDeAltaMesa = { pantalla = Pantalla.AltaMesa(p.perfil) }
        )

        // --- Nuevos flujos Sprint 3 ---
        is Pantalla.WaitlistJoin -> WaitlistJoinScreen(
            perfil = p.perfil,
            onVolver = { pantalla = if (p.perfil != null) Pantalla.Home(p.perfil) else Pantalla.Login },
            onUnidoALista = { entrada ->
                val perfilDestino = p.perfil ?: Perfil(
                    id = entrada.id,
                    nombres = entrada.nombre,
                    apellidos = "",
                    email = "anonimo@tfi.com",
                    rol = "cliente_anonimo",
                    estado = "aprobado"
                )
                SessionManager.iniciarSesion(perfilDestino)
                pantalla = Pantalla.WaitlistConfirmTable(entrada, perfilDestino)
            }
        )

        is Pantalla.WaitlistManage -> WaitlistManageScreen(
            onVolver = { pantalla = Pantalla.Home(p.perfil) },
            onVerMesas = { pantalla = Pantalla.ListaMesas(p.perfil) }
        )

        is Pantalla.WaitlistConfirmTable -> WaitlistConfirmTableScreen(
            miEntrada = p.entrada,
            onMesaConfirmada = { mesa ->
                pantalla = Pantalla.TableOrderMenu(mesa, p.perfil)
            },
            onVolver = { pantalla = Pantalla.Home(p.perfil) }
        )

        is Pantalla.TableOrderMenu -> TableOrderMenuScreen(
            mesa = p.mesa,
            perfil = p.perfil,
            onVolver = { pantalla = Pantalla.Home(p.perfil) },
            onAbrirChat = { pantalla = Pantalla.ChatMesa(p.mesa, p.perfil) },
            onVerEstadoPedido = { pantalla = Pantalla.OrderStatus(p.mesa, p.perfil) },
            onPedidoConfirmado = {
                // Sigue en la carta pero puede volver al Home o consultar estado
            }
        )

        is Pantalla.OrderStatus -> OrderStatusScreen(
            mesa = p.mesa,
            perfil = p.perfil,
            onVolver = { pantalla = Pantalla.Home(p.perfil) },
            onAbrirChat = { pantalla = Pantalla.ChatMesa(p.mesa, p.perfil) },
            onVerCarta = { pantalla = Pantalla.TableOrderMenu(p.mesa, p.perfil) },
            onIrAJuegos = { pantalla = Pantalla.Juegos(p.perfil) },
            onIrAEncuesta = { pantalla = Pantalla.Encuesta(p.mesa, p.perfil) },
            onVerResultados = { pantalla = Pantalla.ResultadosEncuesta(p.mesa, p.perfil) },
            onPedirCuenta = { pantalla = Pantalla.Cuenta(p.mesa, p.perfil) },
            onModificarComanda = { pedido -> pantalla = Pantalla.OrderEdit(pedido, p.perfil) }
        )

        is Pantalla.ChatMesa -> ChatScreen(
            mesa = p.mesa,
            perfil = p.perfil,
            onVolver = {
                pantalla = if (p.desdeHome) {
                    Pantalla.Home(p.perfil)
                } else if (p.perfil.rol == "cliente_registrado" || p.perfil.rol == "cliente_anonimo") {
                    Pantalla.TableOrderMenu(p.mesa, p.perfil)
                } else if (p.perfil.rol == "mozo") {
                    Pantalla.WaiterOrders(p.perfil)
                } else {
                    Pantalla.Home(p.perfil)
                }
            }
        )

        is Pantalla.WaiterOrders -> WaiterOrdersScreen(
            tabInicial = p.tabInicial,
            onVolver = { pantalla = Pantalla.Home(p.perfil) },
            onAbrirChat = { mesaId, numeroMesa ->
                scope.launch {
                    val mesaEncontrada = MesaRepository.getPorId(mesaId) ?: Mesa(
                        id = mesaId,
                        numero = numeroMesa,
                        cantidadComensales = 4,
                        tipo = "estandar",
                        disponibilidad = com.example.tfi.core.data.model.EstadoMesa.OCUPADA.value,
                        fotoUrl = null,
                        codigoQr = "MESA-$numeroMesa"
                    )
                    pantalla = Pantalla.ChatMesa(mesaEncontrada, p.perfil)
                }
            }
        )

        is Pantalla.OrderEdit -> OrderEditScreen(
            pedido = p.pedido,
            onVolver = { pantalla = Pantalla.Home(p.perfil) },
            onReenvioExitoso = { pantalla = Pantalla.Home(p.perfil) }
        )

        is Pantalla.SectorOrders -> SectorOrdersScreen(
            rol = p.rol,
            onVolver = { pantalla = Pantalla.Home(p.perfil) }
        )

        is Pantalla.Juegos -> com.example.tfi.features.games.ui.GamesListScreen(
            perfil = p.perfil,
            onVolver = { pantalla = Pantalla.Home(p.perfil) },
            onSeleccionarWordle = { pantalla = Pantalla.JuegoWordle(p.perfil) },
            onSeleccionarMemoria = { pantalla = Pantalla.JuegoMemoria(p.perfil) },
            onSeleccionarTrivia = { pantalla = Pantalla.JuegoTrivia(p.perfil) }
        )

        is Pantalla.JuegoWordle -> com.example.tfi.features.games.ui.WordleGameScreen(
            perfil = p.perfil,
            onVolver = { pantalla = Pantalla.Juegos(p.perfil) }
        )

        is Pantalla.JuegoMemoria -> com.example.tfi.features.games.ui.MemoriaGameScreen(
            perfil = p.perfil,
            onVolver = { pantalla = Pantalla.Juegos(p.perfil) }
        )

        is Pantalla.Encuesta -> com.example.tfi.features.survey.ui.SurveyFormScreen(
            perfil = p.perfil,
            onVolver = { pantalla = Pantalla.OrderStatus(p.mesa, p.perfil) },
            onEnviada = { pantalla = Pantalla.ResultadosEncuesta(p.mesa, p.perfil) },
            onYaRespondida = { pantalla = Pantalla.ResultadosEncuesta(p.mesa, p.perfil) }
        )

        is Pantalla.Cuenta -> com.example.tfi.features.billing.ui.BillScreen(
            mesa = p.mesa,
            perfil = p.perfil,
            onVolver = { pantalla = Pantalla.OrderStatus(p.mesa, p.perfil) },
            onFinalizar = { pantalla = Pantalla.Home(p.perfil) }
        )

        is Pantalla.ResultadosEncuesta -> com.example.tfi.features.survey.ui.SurveyResultsScreen(
            onVolver = { pantalla = Pantalla.OrderStatus(p.mesa, p.perfil) }
        )

        is Pantalla.JuegoTrivia -> com.example.tfi.features.games.ui.TriviaGameScreen(
            perfil = p.perfil,
            onVolver = { pantalla = Pantalla.Juegos(p.perfil) }
        )
    }
}

/**
 * Pantalla principal por rol. Muestra logo, datos de sesión y módulos disponibles.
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
    onVerMesas: () -> Unit,
    onVerListaEspera: () -> Unit = {},
    onVerComandasMozo: () -> Unit = {},
    onIngresoEspera: () -> Unit = {},
    onEscanearMesa: () -> Unit = {},
    onVerComandasSector: (String) -> Unit = {},
    onAbrirChatMozo: (Mesa) -> Unit = {},
    onRegistrarCliente: () -> Unit = {},
    onVerEstadoPedido: (Mesa) -> Unit = {},
    onModificarComanda: (Pedido) -> Unit = {},
    onVerJuegos: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mostrarDialogoMesaChat by remember { mutableStateOf(false) }
    var listaMesasChat by remember { mutableStateOf<List<Mesa>>(emptyList()) }
    var cargandoMesasChat by remember { mutableStateOf(false) }
    var dialogoConsultaSinMesa by remember { mutableStateOf(false) }
    var mesaAsignadaNumero by remember { mutableStateOf<Int?>(null) }
    var mesaAsignadaObj by remember { mutableStateOf<Mesa?>(null) }

    val (iconoRes, descripcion) = when (perfil.rol) {
        "dueno"              -> R.drawable.dueno to "Podés gestionar empleados, mesas, ver reportes y aprobar clientes."
        "supervisor"         -> R.drawable.supervisor to "Podés supervisar operaciones, aprobar clientes y gestionar mesas."
        "metre"              -> R.drawable.metre to "Gestionás la lista de espera y asignás mesas a los clientes."
        "mozo"               -> R.drawable.mozo to "Confirmás y entregás comandas de mesas, respondés consultas en el chat."
        "cocinero"           -> R.drawable.cocinero to "Gestionás el alta de platos y recibís pedidos de cocina."
        "cantinero"          -> R.drawable.cantinero to "Gestionás el alta de bebidas y recibís pedidos de bar."
        "cliente_registrado" -> R.drawable.cliente to "Podés ver la carta, armar tu comanda con tiempo y total, y chatear con tu mozo."
        "cliente_anonimo"    -> R.drawable.cliente to "Ingreso temporal: podés ver la carta y chatear con el mozo asignado."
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
            // Cabecera: logo + bienvenida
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

            // Card de perfil compacta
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

            if (perfil.rol == "cliente_registrado" || perfil.rol == "cliente_anonimo") {
                var pedidoRechazadoActivo by remember { mutableStateOf<Pedido?>(null) }

                val descuentoGanado by SessionManager.descuentoGanado.collectAsState()

                LaunchedEffect(perfil.id) {
                    while (isActive) {
                        try {
                            val entrada = WaitlistRepository.getEntradaActiva(perfil.id, perfil.nombreCompleto)
                            val mId = SessionManager.mesaAsignadaId ?: entrada?.mesaId
                            if (!mId.isNullOrBlank()) {
                                val mesaObj = MesaRepository.getPorId(mId)
                                val num = mesaObj?.numero ?: SessionManager.numeroMesaAsignada ?: 1
                                mesaAsignadaNumero = num
                                mesaAsignadaObj = mesaObj ?: Mesa(
                                    id = mId,
                                    numero = num,
                                    cantidadComensales = 4,
                                    tipo = "estandar",
                                    disponibilidad = "ocupada",
                                    codigoQr = "MESA:$num",
                                    fotoUrl = ""
                                )
                                if (perfil.rol == "cliente_registrado" && !SessionManager.beneficioObtenido) {
                                    val estadiaId = WaitlistRepository.resolverEstadiaId(perfil)
                                    if (estadiaId != null) {
                                        SessionManager.hidratarJuegos(JuegosRepository.getIntentos(estadiaId))
                                    }
                                }
                                val ult = PedidoRepository.getUltimoPedidoMesa(mId)
                                pedidoRechazadoActivo = if (ult != null && ult.estado == "rechazado") ult else null
                            } else {
                                mesaAsignadaNumero = null
                                mesaAsignadaObj = null
                                pedidoRechazadoActivo = null
                            }
                        } catch (_: Exception) {
                        }
                        delay(2500)
                    }
                }
                mesaAsignadaNumero?.let { numMesa ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFE5EDE1),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, ExitoVerde),
                        shadowElevation = 0.dp
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "¡Mesa N° $numMesa Asignada!",
                                color = ExitoVerde,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            descuentoGanado?.let { descuento ->
                                Text(
                                    text = "Descuento conseguido: ${descuento.porcentaje}%",
                                    color = Dorado,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = "Acercate a tu mesa o hacé una consulta rápida al mozo.",
                                color = MarronOscuro,
                                fontSize = 13.sp
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Button(
                                    onClick = onEscanearMesa,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ExitoVerde, contentColor = CremaClaro),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.qr),
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Escanear", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                                Button(
                                    onClick = {
                                        mesaAsignadaObj?.let { onAbrirChatMozo(it) }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BotonPrimario, contentColor = TextoSobreBoton),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.chat),
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Mozo", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                                Button(
                                    onClick = {
                                        mesaAsignadaObj?.let { onVerEstadoPedido(it) }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SuperficieCartaOscura, contentColor = MarronOscuro),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.state),
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Estado", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                // Banner destacado si el mozo rechazó la comanda y solicita modificación (Punto 13)
                pedidoRechazadoActivo?.let { ped ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFF5D8D6),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, ErrorRojo),
                        shadowElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.warning),
                                    contentDescription = null,
                                    tint = ErrorRojo,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Comanda observada por el mozo",
                                    color = ErrorRojo,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Motivo: ${ped.motivoRechazo ?: "Por favor revisá los productos y ajustá tu pedido."}",
                                color = MarronOscuro,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                            Button(
                                onClick = { onModificarComanda(ped) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ErrorRojo, contentColor = CremaClaro),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.pen),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Modificar y Reenviar Comanda", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            // Descripción de módulo disponible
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

            HorizontalDivider(color = BeigeTostado.copy(alpha = 0.5f))

            Text(
                text = "Acciones del Panel",
                color = MarronOscuro,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth()
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (perfil.rol) {
                    "dueno", "supervisor" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BotonAccionCuadrado(
                                numero = 1,
                                titulo = "Agregar\nEmpleado",
                                iconoRes = R.drawable.supervisor,
                                modifier = Modifier.weight(1f),
                                onClick = onAgregarEmpleado
                            )
                            BotonAccionCuadrado(
                                numero = 2,
                                titulo = "Aprobar\nClientes",
                                iconoRes = R.drawable.cliente,
                                modifier = Modifier.weight(1f),
                                onClick = onAprobarClientes
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BotonAccionCuadrado(
                                numero = 3,
                                titulo = "Dar de Alta\nMesa",
                                iconoRes = R.drawable.metre,
                                modifier = Modifier.weight(1f),
                                onClick = onAltaMesa
                            )
                            BotonAccionCuadrado(
                                numero = 4,
                                titulo = "Ver\nMesas",
                                iconoRes = R.drawable.metre,
                                modifier = Modifier.weight(1f),
                                onClick = onVerMesas
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BotonAccionCuadrado(
                                numero = 5,
                                titulo = "Lista de\nEspera",
                                iconoRes = R.drawable.metre,
                                modifier = Modifier.weight(1f),
                                onClick = onVerListaEspera
                            )
                            BotonAccionCuadrado(
                                numero = 6,
                                titulo = "Ver\nComandas",
                                iconoRes = R.drawable.mozo,
                                modifier = Modifier.weight(1f),
                                onClick = onVerComandasMozo
                            )
                        }
                    }

                    "metre" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BotonAccionCuadrado(
                                numero = 1,
                                titulo = "Lista de\nEspera",
                                iconoRes = R.drawable.metre,
                                modifier = Modifier.weight(1f),
                                onClick = onVerListaEspera
                            )
                            BotonAccionCuadrado(
                                numero = 2,
                                titulo = "Ver\nMesas",
                                iconoRes = R.drawable.metre,
                                modifier = Modifier.weight(1f),
                                onClick = onVerMesas
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BotonAccionCuadrado(
                                numero = 3,
                                titulo = "Registrar\nCliente",
                                iconoRes = R.drawable.cliente,
                                modifier = Modifier.weight(0.5f),
                                onClick = onRegistrarCliente
                            )
                            Spacer(Modifier.weight(0.5f))
                        }
                    }

                    "mozo" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BotonAccionCuadrado(
                                numero = 1,
                                titulo = "Ver\nComandas",
                                iconoRes = R.drawable.mozo,
                                modifier = Modifier.weight(1f),
                                onClick = onVerComandasMozo
                            )
                            BotonAccionCuadrado(
                                numero = 2,
                                titulo = "Ver\nMesas",
                                iconoRes = R.drawable.metre,
                                modifier = Modifier.weight(1f),
                                onClick = onVerMesas
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BotonAccionCuadrado(
                                numero = 3,
                                titulo = "Chat con\nMesas",
                                iconoRes = R.drawable.mail,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    cargandoMesasChat = true
                                    scope.launch {
                                        val remotas = MesaRepository.getTodas()
                                        listaMesasChat = if (remotas.isNotEmpty()) {
                                            remotas.sortedBy { it.numero }
                                        } else {
                                            (1..5).map { num ->
                                                Mesa(
                                                    id = "mesa-$num",
                                                    numero = num,
                                                    cantidadComensales = 4,
                                                    tipo = "estandar",
                                                    disponibilidad = "ocupada",
                                                    fotoUrl = null,
                                                    codigoQr = "MESA-$num"
                                                )
                                            }
                                        }
                                        cargandoMesasChat = false
                                        mostrarDialogoMesaChat = true
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    "cocinero" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BotonAccionCuadrado(
                                numero = 1,
                                titulo = "Comandas\nCocina",
                                iconoRes = R.drawable.cocinero,
                                modifier = Modifier.weight(1f),
                                onClick = { onVerComandasSector("cocinero") }
                            )
                            BotonAccionCuadrado(
                                numero = 2,
                                titulo = "Ver Carta\nde Platos",
                                iconoRes = R.drawable.cocinero,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigateToLista("plato") }
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BotonAccionCuadrado(
                                numero = 3,
                                titulo = "Dar de Alta\nPlato",
                                iconoRes = R.drawable.cocinero,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigateToAlta("plato") }
                            )
                            Spacer(Modifier.weight(1f))
                        }
                    }

                    "cantinero" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BotonAccionCuadrado(
                                numero = 1,
                                titulo = "Comandas\nBar",
                                iconoRes = R.drawable.cantinero,
                                modifier = Modifier.weight(1f),
                                onClick = { onVerComandasSector("cantinero") }
                            )
                            BotonAccionCuadrado(
                                numero = 2,
                                titulo = "Ver Carta\nde Bebidas",
                                iconoRes = R.drawable.cantinero,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigateToLista("bebida") }
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BotonAccionCuadrado(
                                numero = 3,
                                titulo = "Dar de Alta\nBebida",
                                iconoRes = R.drawable.cantinero,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigateToAlta("bebida") }
                            )
                            Spacer(Modifier.weight(1f))
                        }
                    }

                    "cliente_registrado", "cliente_anonimo" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BotonAccionCuadrado(
                                numero = 1,
                                titulo = "Lista de\nEspera",
                                iconoRes = R.drawable.cliente,
                                modifier = Modifier.weight(1f),
                                onClick = onIngresoEspera
                            )
                            BotonAccionCuadrado(
                                numero = 2,
                                titulo = "Ocupar Mesa\n(Escanear QR)",
                                iconoRes = R.drawable.qr,
                                modifier = Modifier.weight(1f),
                                onClick = onEscanearMesa
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BotonAccionCuadrado(
                                numero = 3,
                                titulo = "Ver Carta\nde Platos",
                                iconoRes = R.drawable.cocinero,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigateToLista("plato") }
                            )
                            BotonAccionCuadrado(
                                numero = 4,
                                titulo = "Ver Carta\nde Bebidas",
                                iconoRes = R.drawable.cantinero,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigateToLista("bebida") }
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val tieneMesa = mesaAsignadaNumero != null
                            BotonAccionCuadrado(
                                numero = 5,
                                titulo = if (tieneMesa) "Consulta al\nMozo (Mesa $mesaAsignadaNumero)" else "Consulta al\nMozo",
                                iconoRes = R.drawable.mozo,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    if (tieneMesa && mesaAsignadaObj != null) {
                                        onAbrirChatMozo(mesaAsignadaObj!!)
                                    } else {
                                        dialogoConsultaSinMesa = true
                                    }
                                }
                            )
                            BotonAccionCuadrado(
                                numero = 6,
                                titulo = "Estado de\nmi Pedido",
                                iconoRes = R.drawable.mozo,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    if (tieneMesa && mesaAsignadaObj != null) {
                                        onVerEstadoPedido(mesaAsignadaObj!!)
                                    } else {
                                        dialogoConsultaSinMesa = true
                                    }
                                }
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Surface(
                            onClick = onVerJuegos,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = NaranjaTermacota,
                            shadowElevation = 3.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.game),
                                    contentDescription = null,
                                    tint = CremaClaro,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Juegos con Descuentos (10%, 15%, 20%)",
                                    color = CremaClaro,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            CustomButton(
                texto = "Cerrar sesión",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    SoundPlayer.playLogoutSound(context)
                    onCerrarSesion()
                }
            )
        }

        if (mostrarDialogoMesaChat) {
            Dialog(onDismissRequest = { mostrarDialogoMesaChat = false }) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = FondoApp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    shadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "MESAS",
                            color = NaranjaTermacota,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Seleccioná para ver o responder consultas:",
                            color = MarronOscuro,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))

                        if (listaMesasChat.isEmpty()) {
                            Text(
                                text = "No hay mesas registradas actualmente.",
                                color = MarronOscuro,
                                fontSize = 14.sp
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 300.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(listaMesasChat) { mesa ->
                                    val esOcupada = mesa.disponibilidad.equals("ocupada", ignoreCase = true)
                                    Surface(
                                        onClick = {
                                            mostrarDialogoMesaChat = false
                                            onAbrirChatMozo(mesa)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (esOcupada) NaranjaTermacota else CremaClaro,
                                        shadowElevation = 2.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.mail),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp),
                                                    tint = if (esOcupada) Color.White else MarronOscuro
                                                )
                                                Text(
                                                    text = "${mesa.numero}",
                                                    color = if (esOcupada) Color.White else MarronOscuro,
                                                    fontSize = 18.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                            Text(
                                                text = if (esOcupada) "Ocupada" else "Libre",
                                                color = if (esOcupada) Color.White.copy(alpha = 0.9f) else Color.Gray,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        CustomButton(
                            texto = "Cerrar",
                            onClick = { mostrarDialogoMesaChat = false }
                        )
                    }
                }
            }
        }

        CustomDialog(
            visible = dialogoConsultaSinMesa,
            tipo = TipoDialogo.INFORMACION,
            titulo = "Mesa Requerida",
            mensaje = "Para hacer consultas al mozo o acceder al estado del pedido debés tener una mesa asignada por el Mètre. Por favor solicitá una mesa anotándote en la lista de espera.",
            onAceptar = { dialogoConsultaSinMesa = false }
        )
    }
}

@Composable
private fun BotonAccionCuadrado(
    numero: Int,
    titulo: String,
    iconoRes: Int? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(120.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = NaranjaTermacota,
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            Text(
                text = "$numero",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 4.dp, top = 2.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (iconoRes != null) {
                    Icon(
                        painter = painterResource(id = iconoRes),
                        contentDescription = titulo,
                        modifier = Modifier.size(36.dp),
                        tint = CremaClaro
                    )
                    Spacer(Modifier.height(6.dp))
                }
                Text(
                    text = titulo,
                    color = CremaClaro,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = 17.sp
                )
            }
        }
    }
}
package com.example.tfi.features.orders.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.res.painterResource
import com.example.tfi.R
import com.example.tfi.core.data.repository.EncuestaRepository
import com.example.tfi.core.data.SessionManager
import com.example.tfi.core.data.model.EstadoPedido
import com.example.tfi.core.data.model.EstadoSector
import com.example.tfi.core.data.model.Mesa
import com.example.tfi.core.data.model.Pedido
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.theme.*
import com.example.tfi.features.orders.OrdersUiState
import com.example.tfi.features.orders.OrdersViewModel
import com.example.tfi.shared.components.BotonVolverAtras
import com.example.tfi.shared.components.CompanySpinner
import com.example.tfi.shared.components.CustomButton
import com.example.tfi.shared.components.CustomDialog
import com.example.tfi.shared.components.FilaProductoCaja
import com.example.tfi.shared.components.ListaSinCortes
import com.example.tfi.shared.utils.FormatoMoneda
import com.example.tfi.shared.components.TipoDialogo

/**
 * Pantalla para el Cliente: Visualización y seguimiento en tiempo real del estado de su comanda (Puntos 12 y 13).
 * Muestra el stepper de progreso de la comanda, el desglose de productos pedidos para todos los comensales,
 * el importe acumulado en tamaño prominente y el tiempo total estimado de realización.
 */
@Composable
fun OrderStatusScreen(
    mesa: Mesa,
    perfil: Perfil,
    onVolver: () -> Unit,
    onAbrirChat: () -> Unit,
    onVerCarta: () -> Unit,
    onModificarComanda: (Pedido) -> Unit = {},
    onIrAJuegos: (() -> Unit)? = null,
    onIrAEncuesta: (() -> Unit)? = null,
    onVerResultados: (() -> Unit)? = null,
    onPedirCuenta: (() -> Unit)? = null,
    viewModel: OrdersViewModel = viewModel()
) {
    val pedidoActual by viewModel.pedidoActualMesa.collectAsState()
    val estadiaConPedidoConfirmado by viewModel.estadiaConPedidoConfirmado.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    var dialogoError by remember { mutableStateOf<String?>(null) }
    var mostrarModalEncuestas by remember { mutableStateOf(false) }
    var encuestaYaRespondida by remember { mutableStateOf(false) }

    LaunchedEffect(mostrarModalEncuestas) {
        if (mostrarModalEncuestas) {
            val estadia = SessionManager.estadiaId
            encuestaYaRespondida = estadia != null && runCatching { EncuestaRepository.yaRespondio(estadia) }.getOrDefault(false)
        }
    }

    LaunchedEffect(uiState) {
        when (val estado = uiState) {
            is OrdersUiState.Error -> {
                dialogoError = estado.mensaje
                viewModel.resetearEstado()
            }
            is OrdersUiState.Success -> viewModel.resetearEstado()
            else -> Unit
        }
    }

    CompanySpinner(
        visible = uiState is OrdersUiState.Loading,
        mensaje = "Actualizando pedido..."
    )

    if (mostrarModalEncuestas) {
        ModalEncuestas(
            yaRespondida = encuestaYaRespondida,
            onCompletar = {
                mostrarModalEncuestas = false
                onIrAEncuesta?.invoke()
            },
            onVerResultados = {
                mostrarModalEncuestas = false
                onVerResultados?.invoke()
            },
            onCerrar = { mostrarModalEncuestas = false }
        )
    }

    CustomDialog(
        visible = dialogoError != null,
        tipo = TipoDialogo.ERROR,
        titulo = "Estado del pedido",
        mensaje = dialogoError.orEmpty(),
        onAceptar = { dialogoError = null }
    )

    BackHandler {
        onVolver()
    }

    DisposableEffect(mesa.id) {
        viewModel.iniciarObservacionPedidoMesa(mesa.id)
        onDispose {
            viewModel.detenerObservacionPedidoMesa()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Cabecera superior
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                BotonVolverAtras(onVolver = onVolver)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Estado de tu Pedido",
                        color = MarronOscuro,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Mesa N° ${mesa.numero} · Comanda activa",
                        color = TextoSecundario,
                        fontSize = 12.sp
                    )
                }

            }

            val pedido = pedidoActual

            if (pedido == null) {
                // Estado vacío si aún no se registró pedido
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SuperficieCarta,
                    border = BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.6f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.food),
                            contentDescription = null,
                            tint = MarronOscuro,
                            modifier = Modifier.size(42.dp)
                        )
                        Text(
                            text = "Sin pedido en curso",
                            color = MarronOscuro,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Aún no se ha enviado ninguna comanda para la Mesa N° ${mesa.numero}. Podés armar el pedido para todos los comensales desde la carta.",
                            color = TextoSecundario,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = onVerCarta,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BotonPrimario,
                                contentColor = TextoSobreBoton
                            )
                        ) {
                            Text("Ver Carta y Pedir", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                // Banner con estado actual
                EstadoBannerCard(
                    pedido = pedido,
                    onModificarComanda = { onModificarComanda(pedido) },
                    onConfirmarRecepcion = { viewModel.confirmarRecepcion(pedido) }
                )

                // Stepper visual de etapas del pedido
                ProgressStepperCard(estado = pedido.estado)

                AvanceSectoresCard(pedido = pedido)

                // Tarjeta con resumen de productos e importe acumulado (Punto 12)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SuperficieCarta,
                    border = BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.7f)),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Productos de la Comanda",
                                color = MarronOscuro,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = BeigeTostado.copy(alpha = 0.35f)
                            ) {
                                Text(
                                    text = "${pedido.items.sumOf { it.cantidad }} unidades",
                                    color = TextoSecundario,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = BeigeTostado.copy(alpha = 0.4f))

                        val altoPantalla = LocalConfiguration.current.screenHeightDp
                        val filasPermitidas = ((altoPantalla - 560) / 58).coerceIn(2, 4)
                        val filasVisibles = minOf(pedido.items.size.coerceAtLeast(1), filasPermitidas)
                        ListaSinCortes(
                            elementos = pedido.items,
                            alturaMinima = 52.dp,
                            alturaMaxima = 60.dp,
                            espacio = 6.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((56 * filasVisibles + 6 * (filasVisibles - 1)).dp)
                        ) { item ->
                            FilaProductoCaja(
                                nombre = item.nombre,
                                modifier = Modifier.fillMaxSize(),
                                detalle = "${item.cantidad} x ${FormatoMoneda.formatear(item.precioUnitario)} cada uno",
                                valor = FormatoMoneda.formatear(item.subtotal)
                            )
                        }

                        HorizontalDivider(color = BeigeTostado.copy(alpha = 0.5f))

                        // Importe acumulado con buen tamaño y tiempo total estimado (Punto 12)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SuperficieCartaOscura.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "IMPORTE TOTAL:",
                                    color = TextoSecundario,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$${String.format("%.2f", pedido.total)}",
                                    color = NaranjaTermacota,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Spacer(Modifier.height(4.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tiempo total estimado: ",
                                    color = TextoSecundario,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${pedido.tiempoEstimadoMin} minutos",
                                    color = MarronOscuro,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                val recepcionConfirmada = pedido.esEntregado && pedido.recepcionConfirmada
                val juegosHabilitados = onIrAJuegos != null && (estadiaConPedidoConfirmado || pedido.estadoEnum in listOf(
                    EstadoPedido.CONFIRMADO,
                    EstadoPedido.EN_PREPARACION,
                    EstadoPedido.LISTO,
                    EstadoPedido.ENTREGADO
                ))

                if (recepcionConfirmada && onPedirCuenta != null) {
                    BotonAccionPedido(
                        texto = "Mi cuenta",
                        iconoRes = R.drawable.mozo,
                        color = ExitoVerde,
                        relleno = true,
                        onClick = onPedirCuenta,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                val acciones = buildList<AccionPedido> {
                    add(AccionPedido("Consulta al Mozo", R.drawable.chat, NaranjaTermacota, true, onAbrirChat))
                    add(AccionPedido("Ver Carta", R.drawable.food, NaranjaTermacota, true, onVerCarta))
                    if (juegosHabilitados && onIrAJuegos != null) {
                        add(AccionPedido("Juegos con descuentos", R.drawable.game, NaranjaTermacota, true, onIrAJuegos))
                    }
                    if (recepcionConfirmada && (onIrAEncuesta != null || onVerResultados != null)) {
                        add(AccionPedido("Encuestas", R.drawable.pen, NaranjaTermacota, true) { mostrarModalEncuestas = true })
                    }
                }

                acciones.chunked(2).forEach { fila ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        fila.forEach { accion ->
                            BotonAccionPedido(
                                texto = accion.texto,
                                iconoRes = accion.iconoRes,
                                color = accion.color,
                                relleno = accion.relleno,
                                onClick = accion.onClick,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EstadoBannerCard(
    pedido: Pedido,
    onModificarComanda: () -> Unit,
    onConfirmarRecepcion: () -> Unit
) {
    val (titulo, descripcion, colorFondo, colorBorde, colorTexto) = when (pedido.estado) {
        "pendiente" -> Tuple5(
            "Esperando confirmación del mozo",
            "Tu comanda fue enviada al mozo. En breve la revisará para habilitar su elaboración en cocina y bar.",
            SuperficieCarta,
            BeigeTostado,
            MarronOscuro
        )
        "confirmado" -> Tuple5(
            "¡Comanda confirmada por el mozo!",
            "El mozo aprobó el pedido. Ya fue derivado a los sectores de cocina y barra.",
            Color(0xFFE5EDE1),
            ExitoVerde,
            ExitoVerde
        )
        "en_preparacion" -> {
            val (tituloAvance, descripcionAvance) = textoAvanceSectores(pedido)
            Tuple5(
                tituloAvance,
                descripcionAvance,
                Color(0xFFF3DFD5),
                NaranjaTermacota,
                NaranjaTermacota
            )
        }
        "listo" -> Tuple5(
            "¡Tu pedido está listo para servir!",
            textoPedidoListo(pedido),
            Color(0xFFE5EDE1),
            ExitoVerde,
            ExitoVerde
        )
        "entregado" -> if (pedido.recepcionConfirmada) Tuple5(
            "Recepción confirmada",
            "¡Que disfrutes tu comida! Quedate en tu mesa: podés jugar, completar la encuesta y pedir la cuenta cuando quieras. Vas a poder irte cuando el mozo confirme tu pago.",
            Color(0xFFE5EDE1),
            ExitoVerde,
            ExitoVerde
        ) else Tuple5(
            "El mozo entregó tu pedido",
            "Revisá que esté todo lo que pediste y confirmá la recepción para habilitar la encuesta y la cuenta.",
            Color(0xFFE5EDE1),
            ExitoVerde,
            ExitoVerde
        )
        "rechazado" -> Tuple5(
            "Comanda no confirmada por el mozo",
            "Motivo: ${pedido.motivoRechazo ?: "Por favor revisá los productos seleccionados."}",
            Color(0xFFF5D8D6),
            ErrorRojo,
            ErrorRojo
        )
        else -> Tuple5(
            "Estado: ${pedido.estado}",
            "Tu pedido se encuentra en proceso.",
            SuperficieCarta,
            BeigeTostado,
            MarronOscuro
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colorFondo,
        border = BorderStroke(1.5.dp, colorBorde),
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val bannerIcon = when (pedido.estado) {
                    "confirmado" -> R.drawable.cocinero
                    "listo" -> R.drawable.food
                    "rechazado" -> R.drawable.warning
                    else -> null
                }
                if (bannerIcon != null) {
                    Icon(
                        painter = painterResource(id = bannerIcon),
                        contentDescription = null,
                        tint = colorTexto,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = titulo,
                    color = colorTexto,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = descripcion,
                color = MarronOscuro,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            if (pedido.esEntregado && !pedido.recepcionConfirmada) {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onConfirmarRecepcion,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExitoVerde,
                        contentColor = CremaClaro
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Confirmar recepción del pedido", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            if (pedido.estado == "rechazado") {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onModificarComanda,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ErrorRojo,
                        contentColor = CremaClaro
                    ),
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

private fun textoAvanceSectores(pedido: Pedido): Pair<String, String> {
    val sectores = listOf("cocina" to pedido.estadoCocinaEnum, "barra" to pedido.estadoBarEnum)
        .filter { it.second != EstadoSector.NO_APLICA }
    val faltan = sectores.filter { it.second != EstadoSector.LISTO }.map { it.first }
    return when {
        faltan.isEmpty() -> "Tu pedido está terminado" to "Cocina y barra ya terminaron su parte. El mozo lo lleva a tu mesa."
        sectores.size == 1 && faltan.first() == "cocina" ->
            "Falta la cocina" to "Nuestros cocineros están preparando tus platos en este momento."
        sectores.size == 1 ->
            "Falta la barra" to "Nuestros cantineros están preparando tus bebidas en este momento."
        faltan.size == 2 ->
            "Faltan la cocina y la barra" to "Todavía están elaborando tus platos y tus bebidas."
        faltan.first() == "cocina" ->
            "Falta la cocina" to "Las bebidas de la barra ya están listas. Los platos todavía se están preparando."
        else ->
            "Falta la barra" to "Los platos de la cocina ya están listos. Las bebidas todavía se están preparando."
    }
}

private fun textoPedidoListo(pedido: Pedido): String {
    val sectores = listOf("cocina" to pedido.estadoCocinaEnum, "barra" to pedido.estadoBarEnum)
        .filter { it.second != EstadoSector.NO_APLICA }
        .map { it.first }
    val detalle = if (sectores.size == 2) "La cocina y la barra terminaron" else "La ${sectores.firstOrNull() ?: "cocina"} terminó"
    return "$detalle su parte. El mozo ya lo está llevando a tu mesa."
}

@Composable
private fun AvanceSectoresCard(pedido: Pedido) {
    val enMarcha = pedido.estadoEnum in listOf(
        EstadoPedido.CONFIRMADO,
        EstadoPedido.EN_PREPARACION,
        EstadoPedido.LISTO,
        EstadoPedido.ENTREGADO
    )
    val sectores = listOf("Cocina" to pedido.estadoCocinaEnum, "Bar" to pedido.estadoBarEnum)
        .filter { it.second != EstadoSector.NO_APLICA }
    if (!enMarcha || sectores.isEmpty()) return

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SuperficieCarta,
        border = BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.6f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Avance por sector",
                color = MarronOscuro,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            sectores.forEach { (nombre, estado) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = nombre, color = MarronOscuro, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (estado == EstadoSector.LISTO) ExitoVerde.copy(alpha = 0.18f) else BeigeTostado.copy(alpha = 0.35f)
                    ) {
                        Text(
                            text = when (estado) {
                                EstadoSector.LISTO -> "Listo"
                                EstadoSector.EN_PREPARACION -> "Preparando"
                                else -> "En espera"
                            },
                            color = if (estado == EstadoSector.LISTO) ExitoVerde else NaranjaTermacota,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressStepperCard(estado: String) {
    val paso1Hecho = true
    val paso2Hecho = estado in listOf("confirmado", "en_preparacion", "listo", "entregado")
    val paso2Error = estado == "rechazado"
    // Cocina/Bar solo se completa cuando todos los sectores terminaron; mientras falte alguno queda en curso
    val paso3EnCurso = estado in listOf("confirmado", "en_preparacion")
    val paso3Hecho = estado in listOf("listo", "entregado")
    // Servido solo cuando el mozo lo entregó; con el pedido listo queda en curso
    val paso4EnCurso = estado == "listo"
    val paso4Hecho = estado == "entregado"

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SuperficieCarta,
        border = BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.6f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Progreso del Pedido",
                color = MarronOscuro,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StepIcon(label = "Enviado", icon = "1", completado = paso1Hecho, esError = false)
                StepConnector(activo = paso2Hecho)
                StepIcon(label = "Mozo", icon = "2", completado = paso2Hecho, esError = paso2Error)
                StepConnector(activo = paso2Hecho)
                StepIcon(label = "Cocina/Bar", icon = "3", completado = paso3Hecho, esError = false, enCurso = paso3EnCurso)
                StepConnector(activo = paso3Hecho)
                StepIcon(label = "Servido", icon = "4", completado = paso4Hecho, esError = false, enCurso = paso4EnCurso)
            }
        }
    }
}

@Composable
private fun StepIcon(
    label: String,
    icon: String,
    completado: Boolean,
    esError: Boolean,
    enCurso: Boolean = false
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(
                    when {
                        esError -> ErrorRojo
                        completado -> ExitoVerde
                        enCurso -> NaranjaTermacota
                        else -> BeigeTostado.copy(alpha = 0.5f)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (esError) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = null,
                    tint = CremaClaro,
                    modifier = Modifier.size(16.dp)
                )
            } else if (completado) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = CremaClaro,
                    modifier = Modifier.size(16.dp)
                )
            } else if (enCurso) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = CremaClaro,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Text(
                    text = icon,
                    color = MarronOscuro,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Text(
            text = label,
            color = when {
                enCurso -> NaranjaTermacota
                completado || esError -> MarronOscuro
                else -> TextoSecundario
            },
            fontSize = 10.sp,
            fontWeight = if (completado || esError || enCurso) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun RowScope.StepConnector(activo: Boolean) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(2.5.dp)
            .padding(horizontal = 4.dp)
            .background(
                if (activo) ExitoVerde else BeigeTostado.copy(alpha = 0.4f),
                RoundedCornerShape(2.dp)
            )
    )
}

@Composable
private fun ModalEncuestas(
    yaRespondida: Boolean,
    onCompletar: () -> Unit,
    onVerResultados: () -> Unit,
    onCerrar: () -> Unit
) {
    Dialog(onDismissRequest = onCerrar) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SuperficieCarta,
            border = BorderStroke(2.dp, NaranjaTermacota),
            shadowElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Encuestas",
                        color = MarronOscuro,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    IconButton(
                        onClick = onCerrar,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar",
                            tint = MarronOscuro
                        )
                    }
                }
                Text(
                    text = if (yaRespondida) "Ya completaste tu encuesta de esta estadía. Podés ver los resultados de todos los clientes." else "Elegí qué querés hacer.",
                    color = TextoSecundario,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (!yaRespondida) {
                    BotonAccionPedido(
                        texto = "Completar encuesta",
                        iconoRes = R.drawable.pen,
                        color = NaranjaTermacota,
                        relleno = true,
                        onClick = onCompletar,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                BotonAccionPedido(
                    texto = "Ver resultados",
                    iconoRes = R.drawable.state,
                    color = NaranjaTermacota,
                    relleno = false,
                    onClick = onVerResultados,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private data class AccionPedido(
    val texto: String,
    val iconoRes: Int,
    val color: Color,
    val relleno: Boolean,
    val onClick: () -> Unit
)

@Composable
private fun BotonAccionPedido(
    texto: String,
    iconoRes: Int,
    color: Color,
    relleno: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contenido: @Composable RowScope.() -> Unit = {
        Icon(
            painter = painterResource(id = iconoRes),
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = texto,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            lineHeight = 15.sp,
            textAlign = TextAlign.Center
        )
    }
    if (relleno) {
        Button(
            onClick = onClick,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = TextoSobreBoton),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            modifier = modifier.height(44.dp),
            content = contenido
        )
    } else {
        OutlinedButton(
            onClick = onClick,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.5.dp, color),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            modifier = modifier.height(44.dp),
            content = contenido
        )
    }
}

private data class Tuple5<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)

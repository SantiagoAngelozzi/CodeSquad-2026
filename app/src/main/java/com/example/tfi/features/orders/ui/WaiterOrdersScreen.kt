package com.example.tfi.features.orders.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.core.data.SessionManager
import com.example.tfi.core.data.model.Cuenta
import com.example.tfi.core.data.model.EstadoCuenta
import com.example.tfi.core.data.model.EstadoSector
import com.example.tfi.core.data.model.Pedido
import com.example.tfi.core.data.model.Sector
import com.example.tfi.core.theme.*
import com.example.tfi.features.billing.WaiterBillsUiState
import com.example.tfi.features.billing.WaiterBillsViewModel
import com.example.tfi.features.orders.OrdersUiState
import com.example.tfi.features.orders.OrdersViewModel
import com.example.tfi.shared.components.*
import com.example.tfi.shared.utils.FormatoMoneda

/**
 * Pantalla para el Mozo: Gestión y confirmación/rechazo de comandas (Punto 13).
 * Mantiene el redondeo uniforme RoundedCornerShape(10.dp) en botones de confirmar y rechazar.
 */
@Composable
fun WaiterOrdersScreen(
    onVolver: () -> Unit,
    onAbrirChat: (mesaId: String, numeroMesa: Int) -> Unit = { _, _ -> },
    tabInicial: Int = 0,
    viewModel: OrdersViewModel = viewModel(),
    facturacion: WaiterBillsViewModel = viewModel()
) {
    val context = LocalContext.current
    val pedidosPendientes by viewModel.pedidosPendientes.collectAsState()
    val pedidosEnCurso by viewModel.pedidosEnCurso.collectAsState()
    val cuentas by facturacion.cuentas.collectAsState()
    val estadoFacturacion by facturacion.uiState.collectAsState()
    var tabActual by remember { mutableIntStateOf(tabInicial) }
    var cuentaParaConfirmar by remember { mutableStateOf<Cuenta?>(null) }
    var pedidoParaEntregar by remember { mutableStateOf<Pedido?>(null) }
    val uiState by viewModel.uiState.collectAsState()

    var pedidoParaRechazar by remember { mutableStateOf<Pedido?>(null) }
    var motivoRechazo by remember { mutableStateOf("") }
    var errorMotivo by remember { mutableStateOf<String?>(null) }
    var dialogoResultado by remember { mutableStateOf<Pair<TipoDialogo, String>?>(null) }

    BackHandler {
        onVolver()
    }

    DisposableEffect(Unit) {
        viewModel.iniciarObservacionPedidosPendientes()
        facturacion.iniciarObservacion()
        onDispose {
            viewModel.detenerObservacionPedidosPendientes()
            facturacion.detenerObservacion()
        }
    }

    LaunchedEffect(uiState) {
        when (val estado = uiState) {
            is OrdersUiState.Error -> {
                dialogoResultado = TipoDialogo.ERROR to estado.mensaje
                viewModel.resetearEstado()
            }
            is OrdersUiState.Success -> {
                viewModel.resetearEstado()
            }
            else -> Unit
        }
    }

    CompanySpinner(
        visible = uiState is OrdersUiState.Loading || estadoFacturacion is WaiterBillsUiState.Loading,
        mensaje = if (estadoFacturacion is WaiterBillsUiState.Loading) "Confirmando pago..." else "Actualizando comanda..."
    )

    CustomDialog(
        visible = estadoFacturacion is WaiterBillsUiState.Success,
        tipo = TipoDialogo.EXITO,
        titulo = "Cuentas",
        mensaje = (estadoFacturacion as? WaiterBillsUiState.Success)?.mensaje.orEmpty(),
        onAceptar = { facturacion.resetearEstado() }
    )

    CustomDialog(
        visible = estadoFacturacion is WaiterBillsUiState.Error,
        tipo = TipoDialogo.ERROR,
        titulo = "No se pudo confirmar el pago",
        mensaje = (estadoFacturacion as? WaiterBillsUiState.Error)?.mensaje.orEmpty(),
        onAceptar = { facturacion.resetearEstado() }
    )

    CustomDialog(
        visible = cuentaParaConfirmar != null,
        tipo = TipoDialogo.CONFIRMACION,
        titulo = "Confirmar pago",
        mensaje = "¿Confirmás que recibiste el pago de la Mesa N° ${cuentaParaConfirmar?.numeroMesa} por ${cuentaParaConfirmar?.let { FormatoMoneda.formatear(it.total) }.orEmpty()}? La mesa quedará libre.",
        textBotonOk = "Sí, confirmar",
        textBotonCancel = "Cancelar",
        onAceptar = {
            cuentaParaConfirmar?.let { facturacion.confirmarPago(it, SessionManager.usuario) }
            cuentaParaConfirmar = null
        },
        onCancelar = { cuentaParaConfirmar = null }
    )

    CustomDialog(
        visible = dialogoResultado != null,
        tipo = dialogoResultado?.first ?: TipoDialogo.INFORMACION,
        titulo = "Comandas",
        mensaje = dialogoResultado?.second.orEmpty(),
        onAceptar = { dialogoResultado = null }
    )

    CustomDialog(
        visible = pedidoParaEntregar != null,
        tipo = TipoDialogo.CONFIRMACION,
        titulo = "Entregar pedido",
        mensaje = "¿Confirmás que llevaste el pedido completo (comidas, bebidas y postres) a la Mesa N° ${pedidoParaEntregar?.numeroMesa}?",
        textBotonOk = "Sí, entregar",
        textBotonCancel = "Cancelar",
        onAceptar = {
            pedidoParaEntregar?.let { viewModel.entregarPedido(it) }
            pedidoParaEntregar = null
        },
        onCancelar = { pedidoParaEntregar = null }
    )

    // Diálogo modal para ingresar el motivo de rechazo
    pedidoParaRechazar?.let { pedido ->
        Dialog(
            onDismissRequest = { pedidoParaRechazar = null },
            properties = DialogProperties(decorFitsSystemWindows = false)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SuperficieCarta,
                shadowElevation = 6.dp,
                modifier = Modifier.imePadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Rechazar pedido · Mesa N° ${pedido.numeroMesa}",
                        color = ErrorRojo,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Indicá el motivo del rechazo para que el cliente pueda modificar su comanda (ej: sin stock de un ingrediente o cambio de plato):",
                        color = TextoSecundario,
                        fontSize = 13.sp
                    )

                    CustomTextField(
                        valor = motivoRechazo,
                        onValorCambia = {
                            motivoRechazo = it
                            errorMotivo = null
                        },
                        etiqueta = "Motivo del rechazo",
                        mensajeError = errorMotivo,
                        singleLine = false,
                        minLines = 3,
                        maxLines = 5
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { pedidoParaRechazar = null },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MarronOscuro),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Contorno)
                        ) {
                            Text("Cancelar", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                if (motivoRechazo.trim().isBlank()) {
                                    errorMotivo = "Ingresá un motivo explicativo."
                                    return@Button
                                }
                                viewModel.rechazarPedido(context, pedido, motivoRechazo.trim())
                                pedidoParaRechazar = null
                                motivoRechazo = ""
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ErrorRojo,
                                contentColor = CremaClaro
                            )
                        ) {
                            Text("Rechazar", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cabecera estándar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            BotonVolverAtras(onVolver = onVolver)
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Comandas - Mozo",
                color = MarronOscuro,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            text = when (tabActual) {
                0 -> "Revisá, confirmá o rechazá los pedidos enviados por los comensales."
                1 -> "Seguí cada parte del pedido y entregalo cuando esté completo."
                else -> "Confirmá los pagos de los clientes para liberar sus mesas."
            },
            color = TextoSecundario,
            fontSize = 14.sp,
            modifier = Modifier.padding(start = 4.dp)
        )

        TabRow(
            selectedTabIndex = tabActual,
            containerColor = SuperficieCarta,
            contentColor = NaranjaTermacota
        ) {
            Tab(
                selected = tabActual == 0,
                onClick = { tabActual = 0 },
                text = { Text("Pendientes (${pedidosPendientes.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                selectedContentColor = NaranjaTermacota,
                unselectedContentColor = TextoSecundario
            )
            Tab(
                selected = tabActual == 1,
                onClick = { tabActual = 1 },
                text = { Text("En curso (${pedidosEnCurso.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                selectedContentColor = NaranjaTermacota,
                unselectedContentColor = TextoSecundario
            )
            Tab(
                selected = tabActual == 2,
                onClick = { tabActual = 2 },
                text = { Text("Cuentas (${cuentas.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                selectedContentColor = NaranjaTermacota,
                unselectedContentColor = TextoSecundario
            )
        }

        if (tabActual == 2) {
            ListadoCuentas(
                cuentas = cuentas,
                onConfirmar = { cuentaParaConfirmar = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        } else if (tabActual == 1) {
            ListadoPedidosEnCurso(
                pedidos = pedidosEnCurso,
                onEntregar = { pedidoParaEntregar = it },
                onAbrirChat = onAbrirChat,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        } else if (pedidosPendientes.isEmpty() && uiState !is OrdersUiState.Loading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SuperficieCarta,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text(
                        text = "No hay pedidos pendientes de confirmación en este momento.",
                        color = TextoSecundario,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else {
            ListaSinCortes(
                elementos = pedidosPendientes,
                alturaMinima = ALTURA_MINIMA_COMANDA,
                alturaMaxima = ALTURA_MAXIMA_COMANDA,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                espacio = 12.dp
            ) { pedido ->
                CardPedidoPendiente(
                    pedido = pedido,
                    onConfirmar = { viewModel.confirmarPedido(context, pedido) },
                    onRechazar = {
                        motivoRechazo = ""
                        errorMotivo = null
                        pedidoParaRechazar = pedido
                    },
                    onAbrirChat = { onAbrirChat(pedido.mesaId, pedido.numeroMesa) }
                )
            }
        }
    }
}

@Composable
private fun ListadoCuentas(
    cuentas: List<Cuenta>,
    onConfirmar: (Cuenta) -> Unit,
    modifier: Modifier = Modifier
) {
    if (cuentas.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SuperficieCarta,
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = "No hay cuentas solicitadas ni pagos por confirmar en este momento.",
                    color = TextoSecundario,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(24.dp)
                )
            }
        }
        return
    }

    ListaSinCortes(
        elementos = cuentas,
        alturaMinima = 250.dp,
        alturaMaxima = 330.dp,
        modifier = modifier,
        espacio = 12.dp
    ) { cuenta ->
        CardCuenta(cuenta = cuenta, onConfirmar = { onConfirmar(cuenta) })
    }
}

@Composable
private fun CardCuenta(cuenta: Cuenta, onConfirmar: () -> Unit) {
    val pagada = cuenta.estadoEnum == EstadoCuenta.PAGADA_PENDIENTE
    val conPropina = cuenta.propinaPorcentaje != null
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(14.dp),
        color = SuperficieCarta,
        border = androidx.compose.foundation.BorderStroke(if (pagada) 2.dp else 1.dp, if (pagada) ExitoVerde else BeigeTostado),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mesa N° ${cuenta.numeroMesa}",
                        color = MarronOscuro,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = cuenta.nombreCliente,
                        color = TextoSecundario,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (pagada) ExitoVerde.copy(alpha = 0.18f) else BeigeTostado.copy(alpha = 0.35f)
                ) {
                    Text(
                        text = when {
                            pagada -> "Pago realizado"
                            !conPropina -> "Esperando propina"
                            else -> "Por pagar"
                        },
                        color = if (pagada) ExitoVerde else NaranjaTermacota,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            HorizontalDivider(color = BeigeTostado.copy(alpha = 0.5f))

            // Desglose de la cuenta, mismo formato que la cuenta del cliente
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
            ) {
                FilaMontoCuenta("Subtotal", FormatoMoneda.formatear(cuenta.subtotal))
                if (cuenta.descuentoPorcentaje > 0) {
                    FilaMontoCuenta("Descuento ${cuenta.descuentoPorcentaje}%", "- ${FormatoMoneda.formatear(cuenta.descuentoMonto)}")
                }
                FilaMontoCuenta(
                    if (conPropina) "Propina ${cuenta.propinaPorcentaje}%" else "Propina",
                    if (conPropina) FormatoMoneda.formatear(cuenta.propinaMonto) else "Sin escanear"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("TOTAL", color = MarronOscuro, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = FormatoMoneda.formatear(cuenta.total),
                        color = NaranjaTermacota,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }

            if (pagada) {
                Button(
                    onClick = onConfirmar,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ExitoVerde, contentColor = CremaClaro)
                ) {
                    Text("Confirmar pago y liberar mesa", fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BeigeTostado.copy(alpha = 0.25f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (conPropina) "Esperando que el cliente confirme el pago."
                               else "Acercate con los QR de propina para que el cliente pueda pagar.",
                        color = TextoSecundario,
                        fontSize = 13.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FilaMontoCuenta(concepto: String, monto: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(concepto, color = TextoSecundario, fontSize = 14.sp)
        Text(monto, color = MarronOscuro, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ListadoPedidosEnCurso(
    pedidos: List<Pedido>,
    onEntregar: (Pedido) -> Unit,
    onAbrirChat: (mesaId: String, numeroMesa: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (pedidos.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SuperficieCarta,
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = "No hay pedidos en preparación ni listos para entregar en este momento.",
                    color = TextoSecundario,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(24.dp)
                )
            }
        }
        return
    }

    val ordenados = remember(pedidos) {
        pedidos.sortedWith(compareByDescending<Pedido> { it.esListo }.thenBy { it.creadoEn })
    }

    ListaSinCortes(
        elementos = ordenados,
        alturaMinima = ALTURA_MINIMA_COMANDA,
        alturaMaxima = ALTURA_MAXIMA_COMANDA,
        modifier = modifier,
        espacio = 12.dp
    ) { pedido ->
        CardPedidoEnCurso(
            pedido = pedido,
            onEntregar = { onEntregar(pedido) },
            onAbrirChat = { onAbrirChat(pedido.mesaId, pedido.numeroMesa) }
        )
    }
}

private val ALTURA_MINIMA_COMANDA = 330.dp
private val ALTURA_MAXIMA_COMANDA = 560.dp

@Composable
private fun CardPedidoEnCurso(
    pedido: Pedido,
    onEntregar: () -> Unit,
    onAbrirChat: () -> Unit
) {
    val completo = pedido.esListo
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(14.dp),
        color = SuperficieCarta,
        border = androidx.compose.foundation.BorderStroke(if (completo) 2.dp else 1.dp, if (completo) ExitoVerde else BeigeTostado),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mesa N° ${pedido.numeroMesa} · ${pedido.nombreCliente}",
                        color = MarronOscuro,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Fecha: ${pedido.fechaHoraFormateada}",
                        color = TextoSecundario,
                        fontSize = 13.sp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (completo) ExitoVerde.copy(alpha = 0.18f) else BeigeTostado.copy(alpha = 0.35f)
                ) {
                    Text(
                        text = if (completo) "Pedido completo" else "En preparación",
                        color = if (completo) ExitoVerde else NaranjaTermacota,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            HorizontalDivider(color = BeigeTostado.copy(alpha = 0.5f))

            val estadoScroll = rememberScrollState()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .barraDeScroll(estadoScroll)
                    .verticalScroll(estadoScroll)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(Sector.COCINA to "plato", Sector.BAR to "bebida").forEach { (sector, tipo) ->
                    val estadoSector = pedido.estadoSector(sector)
                    if (estadoSector != EstadoSector.NO_APLICA) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (sector == Sector.COCINA) "Cocina" else "Bar",
                                color = MarronOscuro,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (estadoSector == EstadoSector.LISTO) ExitoVerde.copy(alpha = 0.18f) else BeigeTostado.copy(alpha = 0.35f)
                            ) {
                                Text(
                                    text = when (estadoSector) {
                                        EstadoSector.LISTO -> "Listo"
                                        EstadoSector.EN_PREPARACION -> "En preparación"
                                        else -> "Pendiente"
                                    },
                                    color = if (estadoSector == EstadoSector.LISTO) ExitoVerde else NaranjaTermacota,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        pedido.items.filter { it.tipoProducto == tipo }.forEach { item ->
                            FilaProductoCaja(nombre = "${item.cantidad}x ${item.nombre}")
                        }
                    }
                }
            }

            HorizontalDivider(color = BeigeTostado.copy(alpha = 0.5f))

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Demora aproximada: ${pedido.tiempoEstimadoMin} minutos",
                    color = TextoSecundario,
                    fontSize = 13.sp
                )
                Text(
                    text = "Total: ${FormatoMoneda.formatear(pedido.total)}",
                    color = NaranjaTermacota,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            if (completo) {
                Button(
                    onClick = onEntregar,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ExitoVerde, contentColor = CremaClaro)
                ) {
                    Text("Entregar pedido", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            } else {
                Text(
                    text = "Se podrá entregar cuando todos los sectores terminen su parte.",
                    color = TextoSecundario,
                    fontSize = 13.sp
                )
            }

            OutlinedButton(
                onClick = onAbrirChat,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MarronOscuro),
                border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado)
            ) {
                Text("Chat con Mesa ${pedido.numeroMesa}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun CardPedidoPendiente(
    pedido: Pedido,
    onConfirmar: () -> Unit,
    onRechazar: () -> Unit,
    onAbrirChat: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(14.dp),
        color = SuperficieCarta,
        border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mesa N° ${pedido.numeroMesa} · ${pedido.nombreCliente}",
                        color = MarronOscuro,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Fecha: ${pedido.fechaHoraFormateada}",
                        color = TextoSecundario,
                        fontSize = 13.sp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = BeigeTostado.copy(alpha = 0.35f)
                ) {
                    Text(
                        text = "Pendiente",
                        color = NaranjaTermacota,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            HorizontalDivider(color = BeigeTostado.copy(alpha = 0.5f))

            val estadoScroll = rememberScrollState()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .barraDeScroll(estadoScroll)
                    .verticalScroll(estadoScroll)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pedido.items.forEach { item ->
                    FilaProductoCaja(
                        nombre = "${item.cantidad}x ${item.nombre}",
                        detalle = "${FormatoMoneda.formatear(item.precioUnitario)} cada uno",
                        valor = FormatoMoneda.formatear(item.subtotal)
                    )
                }
            }

            HorizontalDivider(color = BeigeTostado.copy(alpha = 0.5f))

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Demora aproximada: ${pedido.tiempoEstimadoMin} minutos",
                    color = TextoSecundario,
                    fontSize = 13.sp
                )
                Text(
                    text = "Total: ${FormatoMoneda.formatear(pedido.total)}",
                    color = NaranjaTermacota,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRechazar,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRojo),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ErrorRojo)
                ) {
                    Text("Rechazar", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                Button(
                    onClick = onConfirmar,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExitoVerde,
                        contentColor = CremaClaro
                    )
                ) {
                    Text("Confirmar", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }

            OutlinedButton(
                onClick = onAbrirChat,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MarronOscuro),
                border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado)
            ) {
                Text("Chat con Mesa ${pedido.numeroMesa}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
        }
    }
}

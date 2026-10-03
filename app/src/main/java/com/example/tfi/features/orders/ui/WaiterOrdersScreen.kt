package com.example.tfi.features.orders.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.example.tfi.core.data.model.Pedido
import com.example.tfi.core.theme.*
import com.example.tfi.features.orders.OrdersUiState
import com.example.tfi.features.orders.OrdersViewModel
import com.example.tfi.shared.components.*

/**
 * Pantalla para el Mozo: Gestión y confirmación/rechazo de comandas (Punto 13).
 * Mantiene el redondeo uniforme RoundedCornerShape(10.dp) en botones de confirmar y rechazar.
 */
@Composable
fun WaiterOrdersScreen(
    onVolver: () -> Unit,
    onAbrirChat: (mesaId: String, numeroMesa: Int) -> Unit = { _, _ -> },
    viewModel: OrdersViewModel = viewModel()
) {
    val context = LocalContext.current
    val pedidosPendientes by viewModel.pedidosPendientes.collectAsState()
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
        onDispose {
            viewModel.detenerObservacionPedidosPendientes()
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
        visible = uiState is OrdersUiState.Loading,
        mensaje = "Actualizando comanda..."
    )

    CustomDialog(
        visible = dialogoResultado != null,
        tipo = dialogoResultado?.first ?: TipoDialogo.INFORMACION,
        titulo = "Comandas",
        mensaje = dialogoResultado?.second.orEmpty(),
        onAceptar = { dialogoResultado = null }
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
                text = "Comandas Pendientes - Mozo",
                color = MarronOscuro,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            text = "Revisá, confirmá o rechazá los pedidos enviados por los comensales.",
            color = TextoSecundario,
            fontSize = 14.sp,
            modifier = Modifier.padding(start = 4.dp)
        )

        if (pedidosPendientes.isEmpty() && uiState !is OrdersUiState.Loading) {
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(pedidosPendientes, key = { it.id }) { pedido ->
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
}

@Composable
private fun CardPedidoPendiente(
    pedido: Pedido,
    onConfirmar: () -> Unit,
    onRechazar: () -> Unit,
    onAbrirChat: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SuperficieCarta,
        border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mesa N° ${pedido.numeroMesa} · ${pedido.nombreCliente}",
                    color = MarronOscuro,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = BeigeTostado.copy(alpha = 0.35f)
                ) {
                    Text(
                        text = "Pendiente",
                        color = NaranjaTermacota,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            HorizontalDivider(color = BeigeTostado.copy(alpha = 0.5f))

            // Detalle de ítems
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                pedido.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${item.cantidad}x ${item.nombre}",
                            color = MarronOscuro,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "$${String.format("%.2f", item.subtotal)}",
                            color = TextoSecundario,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            HorizontalDivider(color = BeigeTostado.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Aprox: ~${pedido.tiempoEstimadoMin} min",
                    color = TextoSecundario,
                    fontSize = 13.sp
                )
                Text(
                    text = "Total: $${String.format("%.2f", pedido.total)}",
                    color = NaranjaTermacota,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // Botones Rechazar y Confirmar con redondeo uniforme RoundedCornerShape(10.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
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

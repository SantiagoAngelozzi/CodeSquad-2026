package com.example.tfi.features.orders.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.core.data.model.ItemPedido
import com.example.tfi.core.data.model.Pedido
import com.example.tfi.core.theme.*
import com.example.tfi.features.orders.OrdersUiState
import com.example.tfi.features.orders.OrdersViewModel
import com.example.tfi.shared.components.*
import com.example.tfi.shared.utils.VibrationHelper

/**
 * Pantalla para que el cliente modifique una comanda que fue rechazada por el mozo (Punto 13).
 * Sigue el patrón visual estandarizado de ProductFormScreen.
 */
@Composable
fun OrderEditScreen(
    pedido: Pedido,
    onVolver: () -> Unit,
    onReenvioExitoso: () -> Unit = {},
    viewModel: OrdersViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    // Copia mutable de las cantidades de los ítems
    var itemsEditados by remember { mutableStateOf(pedido.items) }
    var dialogoResultado by remember { mutableStateOf<Pair<TipoDialogo, String>?>(null) }

    BackHandler {
        onVolver()
    }

    LaunchedEffect(uiState) {
        when (val estado = uiState) {
            is OrdersUiState.Success -> {
                dialogoResultado = TipoDialogo.EXITO to "¡Tu comanda modificada fue reenviada al mozo exitosamente!"
                viewModel.resetearEstado()
            }
            is OrdersUiState.Error -> {
                dialogoResultado = TipoDialogo.ERROR to estado.mensaje
                viewModel.resetearEstado()
            }
            else -> Unit
        }
    }

    val totalCalculado = remember(itemsEditados) {
        itemsEditados.sumOf { it.subtotal }
    }

    CustomDialog(
        visible = dialogoResultado != null,
        tipo = dialogoResultado?.first ?: TipoDialogo.INFORMACION,
        titulo = if (dialogoResultado?.first == TipoDialogo.EXITO) "Comanda Reenviada" else "Atención",
        mensaje = dialogoResultado?.second.orEmpty(),
        onAceptar = {
            val exito = dialogoResultado?.first == TipoDialogo.EXITO
            dialogoResultado = null
            if (exito) onReenvioExitoso()
        }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(
                modifier = Modifier
                    .statusBarsPadding()
                    .height(8.dp)
            )

            // Cabecera uniforme (patrón ProductFormScreen)
            Row(verticalAlignment = Alignment.CenterVertically) {
                BotonVolverAtras(onVolver = onVolver)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Modificar Comanda",
                    color = MarronOscuro,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Caja destacando el motivo de rechazo del mozo
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = ErrorRojo.copy(alpha = 0.12f),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, ErrorRojo)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "⚠️", fontSize = 20.sp)
                        Text(
                            text = "Motivo del rechazo del mozo:",
                            color = ErrorRojo,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = pedido.motivoRechazo ?: "Por favor revisá y ajustá las cantidades de tu pedido.",
                        color = MarronOscuro,
                        fontSize = 14.sp,
                        lineHeight = 19.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Ajustá los productos de tu pedido:",
                color = MarronOscuro,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Lista de ítems a editar
            itemsEditados.forEachIndexed { index, item ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = SuperficieCarta,
                    border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.nombre,
                                color = MarronOscuro,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$${String.format("%.2f", item.precioUnitario)} c/u",
                                color = TextoSecundario,
                                fontSize = 13.sp
                            )
                        }

                        // Selector de cantidad (+ / -)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val actual = item.cantidad
                                    val nuevaLista = itemsEditados.toMutableList()
                                    if (actual > 1) {
                                        nuevaLista[index] = item.copy(
                                            cantidad = actual - 1,
                                            subtotal = item.precioUnitario * (actual - 1)
                                        )
                                    } else {
                                        nuevaLista.removeAt(index)
                                    }
                                    itemsEditados = nuevaLista
                                },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(34.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, NaranjaTermacota)
                            ) {
                                Text("-", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = NaranjaTermacota)
                            }

                            Text(
                                text = "${item.cantidad}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MarronOscuro
                            )

                            Button(
                                onClick = {
                                    val actual = item.cantidad
                                    val nuevaLista = itemsEditados.toMutableList()
                                    nuevaLista[index] = item.copy(
                                        cantidad = actual + 1,
                                        subtotal = item.precioUnitario * (actual + 1)
                                    )
                                    itemsEditados = nuevaLista
                                },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(34.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BotonPrimario,
                                    contentColor = TextoSobreBoton
                                )
                            ) {
                                Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Total actualizado
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = SuperficieCartaOscura
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Nuevo total:",
                        color = MarronOscuro,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$${String.format("%.2f", totalCalculado)}",
                        color = NaranjaTermacota,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Botón principal de guardado / reenvío
            CustomButton(
                texto = "Reenviar comanda al mozo",
                habilitado = itemsEditados.isNotEmpty() && uiState !is OrdersUiState.Loading,
                onClick = {
                    if (itemsEditados.isEmpty()) {
                        VibrationHelper.vibrarError(context)
                        dialogoResultado = TipoDialogo.ERROR to "Debés tener al menos un producto en la comanda."
                        return@CustomButton
                    }
                    viewModel.reenviarPedidoModificado(
                        context = context,
                        pedidoOriginal = pedido,
                        itemsModificados = itemsEditados
                    )
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Botón para cancelar el pedido definitivamente
            OutlinedButton(
                onClick = {
                    viewModel.cancelarPedido(pedido.id)
                    dialogoResultado = TipoDialogo.INFORMACION to "La comanda ha sido cancelada definitivamente."
                },
                enabled = uiState !is OrdersUiState.Loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRojo),
                border = androidx.compose.foundation.BorderStroke(1.dp, ErrorRojo)
            ) {
                Text("Cancelar comanda definitivamente", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        CompanySpinner(
            visible = uiState is OrdersUiState.Loading,
            mensaje = "Reenviando comanda..."
        )
    }
}

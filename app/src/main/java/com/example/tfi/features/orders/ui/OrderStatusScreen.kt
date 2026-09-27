package com.example.tfi.features.orders.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.core.data.model.EstadoPedido
import com.example.tfi.core.theme.*
import com.example.tfi.features.orders.OrdersViewModel
import com.example.tfi.shared.components.BotonVolverAtras
import com.example.tfi.shared.components.CustomButton

/**
 * Punto 19. Pantalla separada de TableOrderMenuScreen a propósito, para no
 * pisar ese archivo mientras Catriel lo sigue tocando. Muestra el estado
 * del pedido en vivo (reutiliza la observación que ya existe en el
 * ViewModel) y, una vez ENTREGADO, habilita el paso a juegos/encuesta/cuenta.
 */
@Composable
fun OrderStatusScreen(
    mesaId: String,
    onIrAJuegos: () -> Unit,
    onIrAEncuesta: () -> Unit,
    onPedirCuenta: () -> Unit,
    onVolver: () -> Unit,
    viewModel: OrdersViewModel = viewModel()
) {
    val pedido by viewModel.pedidoActualMesa.collectAsState()

    DisposableEffect(mesaId) {
        viewModel.iniciarObservacionPedidoMesa(mesaId)
        onDispose { viewModel.detenerObservacionPedidoMesa() }
    }

    val (etiquetaEstado, descripcion) = when (pedido?.estadoEnum) {
        EstadoPedido.PENDIENTE -> "Enviado" to "Tu pedido está esperando la confirmación del mozo."
        EstadoPedido.CONFIRMADO -> "Confirmado" to "El mozo confirmó tu pedido, ya se envió a cocina/bar."
        EstadoPedido.EN_PREPARACION -> "En preparación" to "Están preparando tu pedido."
        EstadoPedido.LISTO -> "¡Listo!" to "Tu pedido está listo, el mozo ya te lo está trayendo."
        EstadoPedido.ENTREGADO -> "Entregado" to "¡Que lo disfrutes!"
        EstadoPedido.RECHAZADO -> "Rechazado" to (pedido?.motivoRechazo ?: "El mozo rechazó el pedido.")
        else -> "Sin pedido activo" to "Todavía no hiciste ningún pedido en esta mesa."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BotonVolverAtras(onVolver = onVolver)
            Spacer(Modifier.width(8.dp))
            Text("Estado de tu pedido", color = MarronOscuro, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }

        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(14.dp),
            color = SuperficieCarta,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(etiquetaEstado, color = MarronOscuro, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(8.dp))
                Text(descripcion, color = TextoSecundario, fontSize = 14.sp)
                Spacer(Modifier.height(24.dp))

                if (pedido?.estadoEnum == EstadoPedido.LISTO) {
                    CustomButton(
                        texto = "Confirmar recepción",
                        modifier = Modifier.height(46.dp),
                        onClick = { pedido?.let { viewModel.confirmarRecepcion(it) } }
                    )
                }

                if (pedido?.estadoEnum == EstadoPedido.ENTREGADO) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CustomButton(texto = "Ir a los juegos", modifier = Modifier.height(44.dp), onClick = onIrAJuegos)
                        CustomButton(texto = "Completar encuesta", modifier = Modifier.height(44.dp), onClick = onIrAEncuesta)
                        CustomButton(texto = "Pedir la cuenta", modifier = Modifier.height(44.dp), onClick = onPedirCuenta)
                    }
                }
            }
        }
    }
}
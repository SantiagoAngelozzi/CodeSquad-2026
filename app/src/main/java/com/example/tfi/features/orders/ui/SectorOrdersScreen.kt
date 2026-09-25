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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.core.data.model.Pedido
import com.example.tfi.core.theme.*
import com.example.tfi.features.orders.OrdersViewModel
import com.example.tfi.shared.components.BotonVolverAtras
import com.example.tfi.shared.components.CustomButton

/**
 * Pantalla para visualización de comandas derivadas a Cocina (Punto 16) o Bar (Punto 17).
 * Los pedidos confirmados por el mozo aparecen agrupados por mesa con sus respectivos ítems.
 */
@Composable
fun SectorOrdersScreen(
    rol: String, // "cocinero" o "cantinero"
    onVolver: () -> Unit,
    viewModel: OrdersViewModel = viewModel()
) {
    val sector = if (rol == "cocinero") "cocina" else "bar"
    val tipoProducto = if (rol == "cocinero") "plato" else "bebida"
    val pedidosSector by viewModel.pedidosSector.collectAsState()

    BackHandler {
        onVolver()
    }

    DisposableEffect(sector) {
        viewModel.iniciarObservacionSector(sector)
        onDispose {
            viewModel.detenerObservacionSector()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Cabecera
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            BotonVolverAtras(onVolver = onVolver)
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = if (rol == "cocinero") "Comandas de Cocina" else "Comandas de Bar",
                    color = MarronOscuro,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (rol == "cocinero") "Platos pendientes por mesa" else "Bebidas pendientes por mesa",
                    color = TextoSecundario,
                    fontSize = 13.sp
                )
            }
        }

        if (pedidosSector.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SuperficieCarta,
                    border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.6f)),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No hay pedidos pendientes en este momento.",
                            color = MarronOscuro,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Cuando el mozo confirme una comanda, los ${if (rol == "cocinero") "platos" else "tragos"} aparecerán aquí de forma automática.",
                            color = TextoSecundario,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(pedidosSector, key = { it.id }) { pedido ->
                    val itemsSector = pedido.items.filter { it.tipoProducto == tipoProducto }
                    TarjetaPedidoSector(
                        pedido = pedido,
                        itemsSector = itemsSector,
                        onMarcarListo = {
                            viewModel.marcarPedidoListo(pedido, sector)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaPedidoSector(
    pedido: Pedido,
    itemsSector: List<com.example.tfi.core.data.model.ItemPedido>,
    onMarcarListo: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SuperficieCarta,
        border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.7f)),
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Fila superior: Mesa y comensal
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Mesa N° ${pedido.numeroMesa}",
                        color = MarronOscuro,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Comensal: ${pedido.nombreCliente}",
                        color = TextoSecundario,
                        fontSize = 13.sp
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NaranjaTermacota.copy(alpha = 0.15f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, NaranjaTermacota.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "⏱ ~${pedido.tiempoEstimadoMin} min",
                        color = NaranjaTermacota,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = BeigeTostado.copy(alpha = 0.5f), thickness = 1.dp)

            // Lista de ítems del sector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsSector.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${item.cantidad}x  ${item.nombre}",
                            color = MarronOscuro,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Botón Marcar Listo
            CustomButton(
                texto = "✓ Marcar Listo para Servir",
                onClick = onMarcarListo,
                modifier = Modifier.fillMaxWidth().height(44.dp)
            )
        }
    }
}

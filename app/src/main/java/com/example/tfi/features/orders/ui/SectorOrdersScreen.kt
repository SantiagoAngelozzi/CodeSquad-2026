package com.example.tfi.features.orders.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import com.example.tfi.R
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.core.data.model.EstadoSector
import com.example.tfi.core.data.model.ItemPedido
import com.example.tfi.core.data.model.Pedido
import com.example.tfi.core.theme.*
import com.example.tfi.features.orders.OrdersUiState
import com.example.tfi.features.orders.OrdersViewModel
import com.example.tfi.shared.components.BotonVolverAtras
import com.example.tfi.shared.components.CompanySpinner
import com.example.tfi.shared.components.CustomDialog
import com.example.tfi.shared.components.TipoDialogo
import com.example.tfi.shared.utils.VibrationHelper

/**
 * Pantalla para visualización de comandas derivadas a Cocina (Punto 16) o Bar (Punto 17).
 * Requisitos Punto 16:
 * 1. El sector cocina recibe los productos correspondientes (platos/comidas y postres; sin bebidas).
 * 2. Visualización obligatoria de:
 *    - Número de mesa
 *    - Fecha con hora y minutos (dd/MM/yyyy HH:mm)
 *    - Ítems a elaborar en el sector (nombre y cantidad)
 * 3. Listados agrupados por número de mesa, claramente visibles.
 * 4. Espaciado ergonómico entre pedidos para fácil manipulación por parte del cocinero.
 */
@Composable
fun SectorOrdersScreen(
    rol: String, // "cocinero" o "cantinero"
    onVolver: () -> Unit,
    viewModel: OrdersViewModel = viewModel()
) {
    val context = LocalContext.current
    val sector = if (rol == "cocinero") "cocina" else "bar"
    val tipoProducto = if (rol == "cocinero") "plato" else "bebida"
    val pedidosSector by viewModel.pedidosSector.collectAsState()

    var dialogoConfirmacionListo by remember { mutableStateOf<Pedido?>(null) }
    var dialogoError by remember { mutableStateOf<String?>(null) }
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState) {
        when (val estado = uiState) {
            is OrdersUiState.Error -> {
                dialogoError = estado.mensaje
                viewModel.resetearEstado()
            }
            is OrdersUiState.Success -> {
                VibrationHelper.vibrarExito(context)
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
        visible = dialogoError != null,
        tipo = TipoDialogo.ERROR,
        titulo = if (rol == "cocinero") "Comandas de Cocina" else "Comandas de Bar",
        mensaje = dialogoError.orEmpty(),
        onAceptar = { dialogoError = null }
    )

    BackHandler {
        onVolver()
    }

    DisposableEffect(sector) {
        viewModel.iniciarObservacionSector(sector)
        onDispose {
            viewModel.detenerObservacionSector()
        }
    }

    // Filtrar pedidos que contengan ítems para este sector y agrupar por mesa
    val pedidosAgrupadosPorMesa = remember(pedidosSector, tipoProducto) {
        pedidosSector
            .filter { pedido -> pedido.items.any { it.tipoProducto == tipoProducto } }
            .groupBy { it.numeroMesa }
            .toSortedMap()
    }

    CustomDialog(
        visible = dialogoConfirmacionListo != null,
        tipo = TipoDialogo.CONFIRMACION,
        titulo = "Confirmar entrega a mozo",
        mensaje = "¿Confirmás que todos los ${if (rol == "cocinero") "platos" else "bebidas"} de la Mesa N° ${dialogoConfirmacionListo?.numeroMesa} están listos para ser retirados por el mozo?",
        textBotonOk = "Sí, marcar listo",
        textBotonCancel = "Cancelar",
        onAceptar = {
            dialogoConfirmacionListo?.let { ped ->
                viewModel.marcarPedidoListo(ped, sector)
            }
            dialogoConfirmacionListo = null
        },
        onCancelar = { dialogoConfirmacionListo = null }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Cabecera estándar del sector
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
                    text = if (rol == "cocinero") "Platos pendientes agrupados por mesa" else "Bebidas pendientes agrupadas por mesa",
                    color = TextoSecundario,
                    fontSize = 13.sp
                )
            }
        }

        if (pedidosAgrupadosPorMesa.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SuperficieCarta,
                    border = BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.6f)),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (rol == "cocinero") "No hay platos pendientes en cocina" else "No hay bebidas pendientes en el bar",
                            color = MarronOscuro,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Cuando el mozo confirme los pedidos de los comensales, los ítems de ${if (rol == "cocinero") "cocina" else "bar"} aparecerán aquí automáticamente.",
                            color = TextoSecundario,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        } else {
            // Listado scrolleable con separación ergonómica para cocina (Punto 16)
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                pedidosAgrupadosPorMesa.forEach { (numeroMesa, listaPedidosMesa) ->
                    item(key = "mesa_header_$numeroMesa") {
                        // Encabezado visual destacado de la Mesa
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFE5EDE1),
                            border = BorderStroke(1.5.dp, ExitoVerde),
                            shadowElevation = 0.dp,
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = if (rol == "cocinero") R.drawable.food else R.drawable.cantinero),
                                        contentDescription = null,
                                        tint = ExitoVerde,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = "MESA N° $numeroMesa",
                                        color = ExitoVerde,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SuperficieCartaOscura
                                ) {
                                    val cantItems = listaPedidosMesa.sumOf { p ->
                                        p.items.filter { it.tipoProducto == tipoProducto }.sumOf { it.cantidad }
                                    }
                                    Text(
                                        text = "$cantItems ${if (rol == "cocinero") "plato(s)" else "bebida(s)"}",
                                        color = MarronOscuro,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Tarjetas de pedidos de esa mesa, con amplio espacio intermedio
                    items(listaPedidosMesa, key = { it.id }) { pedido ->
                        val itemsSector = pedido.items.filter { it.tipoProducto == tipoProducto }
                        TarjetaComandaCocina(
                            pedido = pedido,
                            itemsSector = itemsSector,
                            estadoSector = pedido.estadoSector(sector),
                            etiquetaProceso = if (rol == "cocinero") "En Cocina" else "En Barra",
                            iconoProceso = if (rol == "cocinero") R.drawable.cocinero else R.drawable.cantinero,
                            onIniciarCoccion = {
                                viewModel.marcarPedidoEnPreparacion(pedido, sector)
                            },
                            onSolicitarListo = {
                                dialogoConfirmacionListo = pedido
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Tarjeta individual de comanda de cocina (Punto 16).
 * Diseñada para alta legibilidad y fácil manipulación táctil en cocina.
 */
@Composable
private fun TarjetaComandaCocina(
    pedido: Pedido,
    itemsSector: List<ItemPedido>,
    estadoSector: EstadoSector,
    etiquetaProceso: String,
    iconoProceso: Int,
    onIniciarCoccion: () -> Unit,
    onSolicitarListo: () -> Unit
) {
    val enPreparacion = estadoSector == EstadoSector.EN_PREPARACION
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SuperficieCarta,
        border = BorderStroke(1.5.dp, if (enPreparacion) NaranjaTermacota else BeigeTostado),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Fila de Mesa y Estado actual
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mesa N° ${pedido.numeroMesa} · ${pedido.nombreCliente}",
                    color = MarronOscuro,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (enPreparacion) Color(0xFFF3DFD5) else Color(0xFFEFE7DE),
                    border = BorderStroke(1.dp, if (enPreparacion) NaranjaTermacota else Contorno)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        if (enPreparacion) {
                            Icon(
                                painter = painterResource(id = iconoProceso),
                                contentDescription = null,
                                tint = NaranjaTermacota,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = if (enPreparacion) etiquetaProceso else "Confirmado",
                            color = if (enPreparacion) NaranjaTermacota else MarronOscuro,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // 2. Fecha (con hora y minutos) explícita (Punto 16)
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Fecha: ${pedido.fechaHoraFormateada}",
                    color = MarronOscuro,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = "Demora estimada del pedido: ${pedido.tiempoEstimadoMin} minutos",
                    color = TextoSecundario,
                    fontSize = 12.sp
                )
            }

            HorizontalDivider(color = BeigeTostado.copy(alpha = 0.5f), thickness = 1.dp)

            // 3. Ítems a elaborar en el sector (nombre y cantidad) (Punto 16)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsSector.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BotonPrimario.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, BotonPrimario.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "${item.cantidad}x",
                                color = BotonPrimario,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        Text(
                            text = item.nombre,
                            color = MarronOscuro,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // 4. Botones de acción táctiles y ergonómicos de gran tamaño (Punto 16).
            // Apilados a ancho completo: lado a lado el texto se cortaba en pantallas angostas
            if (!enPreparacion) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onIniciarCoccion,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NaranjaTermacota),
                        border = BorderStroke(1.5.dp, NaranjaTermacota)
                    ) {
                        Icon(
                            painter = painterResource(id = iconoProceso),
                            contentDescription = null,
                            tint = NaranjaTermacota,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("En preparación", fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                    }

                    Button(
                        onClick = onSolicitarListo,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ExitoVerde, contentColor = CremaClaro)
                    ) {
                        Text("Listo para servir", fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                    }
                }
            } else {
                Button(
                    onClick = onSolicitarListo,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ExitoVerde, contentColor = CremaClaro)
                ) {
                    Text("Marcar todo listo para servir", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}

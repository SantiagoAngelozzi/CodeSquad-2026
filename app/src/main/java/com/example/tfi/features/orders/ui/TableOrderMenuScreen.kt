package com.example.tfi.features.orders.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.tfi.R
import com.example.tfi.core.data.model.Bebida
import com.example.tfi.core.data.model.ItemPedido
import com.example.tfi.core.data.model.Mesa
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.data.model.Plato
import com.example.tfi.core.data.repository.BebidaRepository
import com.example.tfi.core.data.repository.PlatoRepository
import com.example.tfi.features.orders.pedidoBloqueaNuevo
import com.example.tfi.core.theme.*
import com.example.tfi.features.orders.OrdersUiState
import com.example.tfi.features.orders.OrdersViewModel
import com.example.tfi.shared.components.*
import com.example.tfi.shared.utils.obtenerFotosDisponibles
import com.example.tfi.shared.utils.obtenerModeloImagen
import kotlinx.coroutines.launch

/**
 * Pantalla de carta interactiva para la mesa (Puntos 11 y 12).
 * Muestra 2 productos por scroll (sin exceso de espacio vacío), selector de cantidades,
 * barra fija con total acumulado y acceso directo al chat con el mozo.
 */
@Composable
fun TableOrderMenuScreen(
    mesa: Mesa,
    perfil: Perfil,
    onVolver: () -> Unit,
    onAbrirChat: () -> Unit,
    onPedidoConfirmado: () -> Unit = {},
    onVerEstadoPedido: () -> Unit = {},
    viewModel: OrdersViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val pedidoActualMesa by viewModel.pedidoActualMesa.collectAsState()
    val hayPedidoEnCurso = pedidoBloqueaNuevo(pedidoActualMesa)
    val scope = rememberCoroutineScope()

    var platos by remember { mutableStateOf<List<Plato>>(emptyList()) }
    var bebidas by remember { mutableStateOf<List<Bebida>>(emptyList()) }
    var cargandoDatos by remember { mutableStateOf(true) }
    var pestañaSeleccionada by remember { mutableIntStateOf(0) } // 0: Todos, 1: Platos, 2: Bebidas

    // Mapa de producto ID a cantidad
    var cantidades by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var expandedImageUrl by remember { mutableStateOf<String?>(null) }
    var dialogoConfirmacion by remember { mutableStateOf(false) }
    var dialogoResultado by remember { mutableStateOf<Pair<TipoDialogo, String>?>(null) }

    BackHandler {
        onVolver()
    }

    LaunchedEffect(Unit) {
        viewModel.cargarPedidoMesa(mesa.id)
        cargandoDatos = true
        try {
            platos = PlatoRepository.getActivos()
            bebidas = BebidaRepository.getActivas()
        } catch (e: Exception) {
            // error
        } finally {
            cargandoDatos = false
        }
    }

    LaunchedEffect(uiState) {
        when (val estado = uiState) {
            is OrdersUiState.Success -> {
                dialogoResultado = TipoDialogo.EXITO to "¡Tu pedido fue enviado al mozo! Podés seguir su estado o escribirle por el chat."
                cantidades = emptyMap()
                viewModel.resetearEstado()
            }
            is OrdersUiState.Error -> {
                dialogoResultado = TipoDialogo.ERROR to estado.mensaje
                viewModel.resetearEstado()
            }
            else -> Unit
        }
    }

    // Cálculo de acumulados
    val listaItemsPedido = remember(cantidades, platos, bebidas) {
        val items = mutableListOf<ItemPedido>()
        cantidades.forEach { (id, cant) ->
            if (cant > 0) {
                val plato = platos.firstOrNull { it.id == id }
                if (plato != null) {
                    items.add(
                        ItemPedido(
                            productoId = plato.id,
                            tipoProducto = "plato",
                            nombre = plato.nombre,
                            precioUnitario = plato.precio,
                            cantidad = cant,
                            subtotal = plato.precio * cant
                        )
                    )
                } else {
                    val bebida = bebidas.firstOrNull { it.id == id }
                    if (bebida != null) {
                        items.add(
                            ItemPedido(
                                productoId = bebida.id,
                                tipoProducto = "bebida",
                                nombre = bebida.nombre,
                                precioUnitario = bebida.precio,
                                cantidad = cant,
                                subtotal = bebida.precio * cant
                            )
                        )
                    }
                }
            }
        }
        items
    }

    val totalAcumulado = remember(listaItemsPedido) {
        listaItemsPedido.sumOf { it.subtotal }
    }

    val tiempoMaximoMinutos = remember(cantidades, platos, bebidas) {
        var maxTiempo = 0
        cantidades.forEach { (id, cant) ->
            if (cant > 0) {
                val p = platos.firstOrNull { it.id == id }
                val b = bebidas.firstOrNull { it.id == id }
                val tiempo = p?.tiempoElaboracionMin ?: b?.tiempoElaboracionMin ?: 0
                if (tiempo > maxTiempo) maxTiempo = tiempo
            }
        }
        maxTiempo
    }

    CompanySpinner(
        visible = uiState is OrdersUiState.Loading,
        mensaje = "Enviando comanda..."
    )

    // Diálogo de confirmación del pedido
    if (dialogoConfirmacion) {
        val detalleItems = listaItemsPedido.joinToString("\n") { "• ${it.cantidad}x ${it.nombre}: $${String.format("%.2f", it.subtotal)}" }
        val resumenMensaje = buildString {
            append("¿Deseás enviar el pedido para todos los comensales de la Mesa N° ${mesa.numero}?\n\n")
            append(detalleItems)
            append("\n\nTiempo total estimado: $tiempoMaximoMinutos minutos")
            append("\nTotal acumulado: $${String.format("%.2f", totalAcumulado)}")
            append("\n\nEl pedido quedará a la espera de la confirmación del mozo antes de enviarse a cocina.")
        }
        CustomDialog(
            visible = true,
            tipo = TipoDialogo.CONFIRMACION,
            titulo = "¿Confirmar comanda de la mesa?",
            mensaje = resumenMensaje,
            textBotonOk = "Confirmar y Enviar",
            textBotonCancel = "Seguir Pidiendo",
            onAceptar = {
                dialogoConfirmacion = false
                viewModel.realizarPedido(
                    context = context,
                    mesaId = mesa.id,
                    numeroMesa = mesa.numero,
                    // El cliente anónimo no tiene fila en `perfiles` (su id es el de lista_espera),
                    // así que se envía null para no romper la FK pedidos.cliente_id -> perfiles.id.
                    // El pedido queda igual vinculado a la estadía por lista_espera_id.
                    clienteId = perfil.id.takeIf { perfil.rol == "cliente_registrado" },
                    nombreCliente = perfil.nombreCompleto,
                    items = listaItemsPedido,
                    tiempoEstimado = tiempoMaximoMinutos
                )
            },
            onCancelar = { dialogoConfirmacion = false }
        )
    }

    CustomDialog(
        visible = dialogoResultado != null,
        tipo = dialogoResultado?.first ?: TipoDialogo.INFORMACION,
        titulo = if (dialogoResultado?.first == TipoDialogo.EXITO) "¡Pedido Enviado al Mozo!" else "Aviso",
        mensaje = dialogoResultado?.second.orEmpty(),
        textBotonOk = if (dialogoResultado?.first == TipoDialogo.EXITO) "Ver Estado del Pedido" else "Aceptar",
        onAceptar = {
            val exito = dialogoResultado?.first == TipoDialogo.EXITO
            dialogoResultado = null
            if (exito) {
                onPedidoConfirmado()
                onVerEstadoPedido()
            }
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
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Cabecera con mesa, acceso a Estado y botón de Chat
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SuperficieCartaOscura,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BotonVolverAtras(onVolver = onVolver)
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mesa N° ${mesa.numero}",
                            color = MarronOscuro,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Carta de comanda",
                            color = TextoSecundario,
                            fontSize = 12.sp
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Botón de Estado de Pedido (Punto 12)
                        Button(
                            onClick = onVerEstadoPedido,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SuperficieCarta,
                                contentColor = MarronOscuro
                            ),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.state),
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Estado", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        // Botón de Consulta al Mozo (Punto 11)
                        Button(
                            onClick = onAbrirChat,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BotonPrimario,
                                contentColor = TextoSobreBoton
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.chat),
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Mozo", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            // Banner informativo de comanda para todos los comensales (Punto 12)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SuperficieCarta.copy(alpha = 0.85f),
                border = androidx.compose.foundation.BorderStroke(0.5.dp, BeigeTostado.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.food),
                        contentDescription = null,
                        tint = NaranjaTermacota,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Comanda para todos los comensales · Mesa N° ${mesa.numero}",
                        color = MarronOscuro,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Pestañas de categoría: Todos, Comidas, Bebidas, Postres (Punto 11)
            val palabrasClavePostre = listOf("postre", "torta", "flan", "helado", "dulce", "brownie", "tiramisu", "cheesecake", "volcan", "panqueque", "chocotorta", "budin")
            val esPostre: (Plato) -> Boolean = { p ->
                val texto = (p.nombre + " " + p.descripcion).lowercase()
                palabrasClavePostre.any { texto.contains(it) }
            }
            val comidas = remember(platos) { platos.filter { !esPostre(it) } }
            val postres = remember(platos) { platos.filter { esPostre(it) } }

            TabRow(
                selectedTabIndex = pestañaSeleccionada,
                containerColor = SuperficieCarta,
                contentColor = MarronOscuro,
                divider = {}
            ) {
                Tab(
                    selected = pestañaSeleccionada == 0,
                    onClick = { pestañaSeleccionada = 0 },
                    text = { Text("Todos (${platos.size + bebidas.size})", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                )
                Tab(
                    selected = pestañaSeleccionada == 1,
                    onClick = { pestañaSeleccionada = 1 },
                    text = { Text("Comidas (${comidas.size})", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                )
                Tab(
                    selected = pestañaSeleccionada == 2,
                    onClick = { pestañaSeleccionada = 2 },
                    text = { Text("Bebidas (${bebidas.size})", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                )
                Tab(
                    selected = pestañaSeleccionada == 3,
                    onClick = { pestañaSeleccionada = 3 },
                    text = { Text("Postres (${postres.size})", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                )
            }

            // Lista con 2 ítems por scroll o productos según pestaña seleccionada
            val itemsAMostrar = remember(pestañaSeleccionada, platos, bebidas, comidas, postres) {
                when (pestañaSeleccionada) {
                    1 -> comidas.map { ProductoItem(it.id, "plato", it.nombre, it.descripcion, it.precio, it.tiempoElaboracionMin, obtenerFotosDisponibles(it.foto1Url, it.foto2Url, it.foto3Url, it.nombre)) }
                    2 -> bebidas.map { ProductoItem(it.id, "bebida", it.nombre, it.descripcion, it.precio, it.tiempoElaboracionMin, obtenerFotosDisponibles(it.foto1Url, it.foto2Url, it.foto3Url, it.nombre)) }
                    3 -> postres.map { ProductoItem(it.id, "plato", it.nombre, it.descripcion, it.precio, it.tiempoElaboracionMin, obtenerFotosDisponibles(it.foto1Url, it.foto2Url, it.foto3Url, it.nombre)) }
                    else -> {
                        val lp = platos.map { ProductoItem(it.id, "plato", it.nombre, it.descripcion, it.precio, it.tiempoElaboracionMin, obtenerFotosDisponibles(it.foto1Url, it.foto2Url, it.foto3Url, it.nombre)) }
                        val lb = bebidas.map { ProductoItem(it.id, "bebida", it.nombre, it.descripcion, it.precio, it.tiempoElaboracionMin, obtenerFotosDisponibles(it.foto1Url, it.foto2Url, it.foto3Url, it.nombre)) }
                        lp + lb
                    }
                }
            }

            if (cargandoDatos) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Cargando la carta...", color = TextoSecundario, fontSize = 15.sp)
                }
            } else {
                val verticalPagerState = rememberPagerState(pageCount = { itemsAMostrar.size })

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        VerticalPager(
                            state = verticalPagerState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 28.dp),
                            pageSpacing = 12.dp
                        ) { page ->
                            val prod = itemsAMostrar[page]
                            val cant = cantidades[prod.id] ?: 0
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CardProductoCompacta(
                                    producto = prod,
                                    cantidad = cant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(0.96f),
                                    onIncrementar = {
                                        cantidades = cantidades + (prod.id to cant + 1)
                                    },
                                    onDecrementar = {
                                        if (cant > 1) {
                                            cantidades = cantidades + (prod.id to cant - 1)
                                        } else {
                                            cantidades = cantidades - prod.id
                                        }
                                    },
                                    onFotoClick = { url -> expandedImageUrl = url }
                                )
                            }
                        }

                        // Flechita arriba
                        if (itemsAMostrar.size > 1 && verticalPagerState.currentPage > 0) {
                            Surface(
                                onClick = {
                                    scope.launch { verticalPagerState.animateScrollToPage(verticalPagerState.currentPage - 1) }
                                },
                                shape = CircleShape,
                                color = SuperficieCartaOscura.copy(alpha = 0.9f),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 4.dp)
                                    .size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowUp,
                                    contentDescription = "Desplazar arriba",
                                    tint = MarronOscuro,
                                    modifier = Modifier.padding(2.dp)
                                )
                            }
                        }

                        // Flechita abajo
                        if (itemsAMostrar.size > 1 && verticalPagerState.currentPage < itemsAMostrar.size - 1) {
                            Surface(
                                onClick = {
                                    scope.launch { verticalPagerState.animateScrollToPage(verticalPagerState.currentPage + 1) }
                                },
                                shape = CircleShape,
                                color = SuperficieCartaOscura.copy(alpha = 0.92f),
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 2.dp)
                                    .size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Desplazar abajo",
                                    tint = MarronOscuro,
                                    modifier = Modifier.padding(3.dp)
                                )
                            }
                        }
                    }

                    if (itemsAMostrar.size > 1) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SuperficieCartaOscura.copy(alpha = 0.9f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "${verticalPagerState.currentPage + 1} de ${itemsAMostrar.size}",
                                    color = MarronOscuro,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Barra inferior fija con acumulador y confirmación de pedido (Punto 12)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SuperficieCartaOscura,
                shadowElevation = 8.dp,
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.6f))
            ) {
                // Dos filas: resumen arriba y botones abajo, para que montos grandes no aplasten el texto
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "TOTAL: ",
                                color = TextoSecundario,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                            Text(
                                text = "$${String.format("%.2f", totalAcumulado)}",
                                color = NaranjaTermacota,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        val totalUnidades = listaItemsPedido.sumOf { it.cantidad }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (tiempoMaximoMinutos > 0) "Estimado: $tiempoMaximoMinutos minutos" else "Estimado: 0 minutos",
                                color = MarronOscuro,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            if (totalUnidades > 0) {
                                Text(
                                    text = if (totalUnidades == 1) "1 unidad" else "$totalUnidades unidades",
                                    color = TextoSecundario,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hayPedidoEnCurso) {
                            // Ya hay una comanda enviada en esta estadía: no se permite otra
                            Button(
                                onClick = onVerEstadoPedido,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BotonPrimario,
                                    contentColor = TextoSobreBoton
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                            ) {
                                Text("Pedido en curso · Ver estado", fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                            }
                        } else {
                            if (totalAcumulado > 0) {
                                OutlinedButton(
                                    onClick = { cantidades = emptyMap() },
                                    shape = RoundedCornerShape(10.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, ErrorRojo.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = ErrorRojo
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.height(46.dp)
                                ) {
                                    Text("Limpiar", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                                }
                                Spacer(Modifier.width(8.dp))
                            }

                            Button(
                                onClick = { dialogoConfirmacion = true },
                                enabled = totalAcumulado > 0,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BotonPrimario,
                                    contentColor = TextoSobreBoton,
                                    disabledContainerColor = BeigeTostado.copy(alpha = 0.5f),
                                    disabledContentColor = TextoSecundario.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                            ) {
                                Text("Confirmar Pedido", fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Visor de foto ampliada
        expandedImageUrl?.let { url ->
            ZoomableImageDialog(
                imageUrl = url,
                onDismiss = { expandedImageUrl = null }
            )
        }
    }
}

private data class ProductoItem(
    val id: String,
    val tipo: String,
    val nombre: String,
    val descripcion: String,
    val precio: Double,
    val tiempoMin: Int,
    val fotos: List<String>
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CardProductoCompacta(
    producto: ProductoItem,
    cantidad: Int,
    modifier: Modifier = Modifier,
    onIncrementar: () -> Unit,
    onDecrementar: () -> Unit,
    onFotoClick: (String) -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SuperficieCarta,
        border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.7f)),
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Carrusel individual de fotos (Punto 11: 3 imágenes individuales, centradas, sin recortes ni texto encima)
            val fotos = if (producto.fotos.isEmpty()) {
                obtenerFotosDisponibles(null, null, null, producto.nombre)
            } else {
                producto.fotos
            }
            if (fotos.isNotEmpty()) {
                val pagerState = rememberPagerState(pageCount = { fotos.size })
                val coroutineScope = rememberCoroutineScope()

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = FondoApp.copy(alpha = 0.5f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.5f))
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                            pageSpacing = 0.dp
                        ) { page ->
                            val url = fotos[page]
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = obtenerModeloImagen(url),
                                    contentDescription = "${producto.nombre} - Foto ${page + 1}",
                                    placeholder = painterResource(id = R.drawable.logo),
                                    error = painterResource(id = R.drawable.logo),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onFotoClick(url) },
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }

                        // Indicador de foto en esquina superior derecha
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MarronOscuro.copy(alpha = 0.75f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "${pagerState.currentPage + 1}/${fotos.size}",
                                color = CremaClaro,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }

                        // Flecha anterior
                        if (pagerState.currentPage > 0) {
                            Surface(
                                onClick = {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                    }
                                },
                                shape = CircleShape,
                                color = SuperficieCartaOscura.copy(alpha = 0.85f),
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = 6.dp)
                                    .size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Foto previa",
                                    tint = MarronOscuro,
                                    modifier = Modifier.padding(6.dp)
                                )
                            }
                        }

                        // Flecha siguiente
                        if (pagerState.currentPage < fotos.size - 1) {
                            Surface(
                                onClick = {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                    }
                                },
                                shape = CircleShape,
                                color = SuperficieCartaOscura.copy(alpha = 0.85f),
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 6.dp)
                                    .size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Foto siguiente",
                                    tint = MarronOscuro,
                                    modifier = Modifier.padding(6.dp)
                                )
                            }
                        }

                        // Puntos inferiores centrados
                        if (fotos.size > 1) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 6.dp)
                                    .background(MarronOscuro.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(fotos.size) { index ->
                                    val activo = pagerState.currentPage == index
                                    Box(
                                        modifier = Modifier
                                            .size(if (activo) 7.dp else 5.dp)
                                            .clip(CircleShape)
                                            .background(if (activo) NaranjaTermacota else CremaClaro.copy(alpha = 0.7f))
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Datos del producto
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = producto.nombre,
                    color = MarronOscuro,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$${String.format("%.2f", producto.precio)}",
                    color = NaranjaTermacota,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = producto.descripcion,
                color = TextoSecundario,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Fila inferior: tiempo estimado y selector de cantidad
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = BeigeTostado.copy(alpha = 0.35f)
                ) {
                    Text(
                        text = "${producto.tiempoMin} minutos",
                        color = MarronOscuro,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                // Selector de cantidad (+ / -)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDecrementar,
                        enabled = cantidad > 0,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(34.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (cantidad > 0) NaranjaTermacota else BeigeTostado)
                    ) {
                        Text("-", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = if (cantidad > 0) NaranjaTermacota else TextoSecundario)
                    }

                    Text(
                        text = "$cantidad",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MarronOscuro
                    )

                    Button(
                        onClick = onIncrementar,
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
}

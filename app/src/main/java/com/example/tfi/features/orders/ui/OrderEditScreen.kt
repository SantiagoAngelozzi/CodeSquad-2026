package com.example.tfi.features.orders.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import com.example.tfi.R
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.tfi.core.data.model.Bebida
import com.example.tfi.core.data.model.ItemPedido
import com.example.tfi.core.data.model.Pedido
import com.example.tfi.core.data.model.Plato
import com.example.tfi.core.data.repository.BebidaRepository
import com.example.tfi.core.data.repository.PlatoRepository
import com.example.tfi.core.theme.*
import com.example.tfi.features.orders.OrdersUiState
import com.example.tfi.features.orders.OrdersViewModel
import com.example.tfi.shared.components.*
import com.example.tfi.shared.utils.VibrationHelper
import com.example.tfi.shared.utils.obtenerModeloImagen
import com.example.tfi.shared.utils.sanitizarUrlFoto
import java.util.Locale

/**
 * Pantalla para que el cliente modifique una comanda que fue rechazada por el mozo (Punto 13).
 * Permite:
 * 1. Visualizar claramente el motivo de rechazo informado por el mozo.
 * 2. Modificar cantidades de los productos actuales (+ / -).
 * 3. Quitar productos de la comanda con botón de eliminación directa o decremento a 0.
 * 4. Agregar nuevos productos de la carta (comidas, bebidas, postres) mediante modal interactivo.
 * 5. Reenviar la comanda modificada con recálculo dinámico de importe y tiempo estimado.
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

    var itemsEditados by remember { mutableStateOf(pedido.items) }
    var dialogoResultado by remember { mutableStateOf<Pair<TipoDialogo, String>?>(null) }

    // Catálogo para agregar productos
    var catalogoPlatos by remember { mutableStateOf<List<Plato>>(emptyList()) }
    var catalogoBebidas by remember { mutableStateOf<List<Bebida>>(emptyList()) }
    var cargandoCatalogo by remember { mutableStateOf(false) }
    var mostrarSelectorProductos by remember { mutableStateOf(false) }

    BackHandler {
        onVolver()
    }

    LaunchedEffect(Unit) {
        cargandoCatalogo = true
        try {
            catalogoPlatos = PlatoRepository.getActivos()
            catalogoBebidas = BebidaRepository.getActivas()
        } catch (_: Exception) {
            // Manejo de contingencia offline
        } finally {
            cargandoCatalogo = false
        }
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

    val tiempoEstimadoTotal = remember(itemsEditados, catalogoPlatos, catalogoBebidas) {
        var maxTiempo = 0
        itemsEditados.forEach { item ->
            val p = catalogoPlatos.firstOrNull { it.id == item.productoId }
            val b = catalogoBebidas.firstOrNull { it.id == item.productoId }
            val t = p?.tiempoElaboracionMin ?: b?.tiempoElaboracionMin ?: 0
            if (t > maxTiempo) maxTiempo = t
        }
        if (maxTiempo > 0) maxTiempo else pedido.tiempoEstimadoMin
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

    // Modal para agregar productos de la carta
    if (mostrarSelectorProductos) {
        ModalSelectorCarta(
            platos = catalogoPlatos,
            bebidas = catalogoBebidas,
            itemsActuales = itemsEditados,
            onAgregarOIncrementar = { prodId, tipo, nombre, precio ->
                val idx = itemsEditados.indexOfFirst { it.productoId == prodId }
                val nuevaLista = itemsEditados.toMutableList()
                if (idx != -1) {
                    val actual = nuevaLista[idx]
                    nuevaLista[idx] = actual.copy(
                        cantidad = actual.cantidad + 1,
                        subtotal = actual.precioUnitario * (actual.cantidad + 1)
                    )
                } else {
                    nuevaLista.add(
                        ItemPedido(
                            pedidoId = pedido.id,
                            productoId = prodId,
                            tipoProducto = tipo,
                            nombre = nombre,
                            precioUnitario = precio,
                            cantidad = 1,
                            subtotal = precio
                        )
                    )
                }
                itemsEditados = nuevaLista
                VibrationHelper.vibrarExito(context)
            },
            onCerrar = { mostrarSelectorProductos = false }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .imePadding()
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(
                modifier = Modifier
                    .statusBarsPadding()
                    .height(8.dp)
            )

            // Cabecera uniforme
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

            // Caja destacando el motivo de rechazo del mozo (fondo pastel sólido uniforme, shadowElevation = 0.dp)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFF5D8D6),
                border = BorderStroke(1.5.dp, ErrorRojo),
                shadowElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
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
                            text = "Motivo del rechazo del mozo:",
                            color = ErrorRojo,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = pedido.motivoRechazo ?: "Por favor revisá y ajustá los productos y cantidades de tu pedido.",
                        color = MarronOscuro,
                        fontSize = 14.sp,
                        lineHeight = 19.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Productos en tu comanda:",
                    color = MarronOscuro,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${itemsEditados.sumOf { it.cantidad }} ítems",
                    color = TextoSecundario,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (itemsEditados.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = SuperficieCarta,
                    border = BorderStroke(1.dp, BeigeTostado)
                ) {
                    Text(
                        text = "No hay productos en la comanda. Agregá platos o bebidas de la carta para continuar.",
                        color = TextoSecundario,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                // Lista de ítems a editar
                itemsEditados.forEachIndexed { index, item ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = SuperficieCarta,
                        border = BorderStroke(1.dp, BeigeTostado)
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
                                    text = "$${String.format(Locale.US, "%.2f", item.precioUnitario)} cada uno  ·  Subtotal: $${String.format(Locale.US, "%.2f", item.subtotal)}",
                                    color = TextoSecundario,
                                    fontSize = 12.sp
                                )
                            }

                            // Controles: - / Cantidad / + / Quitar (🗑️)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                    modifier = Modifier.size(32.dp),
                                    border = BorderStroke(1.dp, NaranjaTermacota)
                                ) {
                                    Text("-", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = NaranjaTermacota)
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
                                    modifier = Modifier.size(32.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BotonPrimario,
                                        contentColor = TextoSobreBoton
                                    )
                                ) {
                                    Text("+", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }

                                // Botón Quitar directo
                                IconButton(
                                    onClick = {
                                        val nuevaLista = itemsEditados.toMutableList()
                                        nuevaLista.removeAt(index)
                                        itemsEditados = nuevaLista
                                        VibrationHelper.vibrarExito(context)
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Quitar producto",
                                        tint = ErrorRojo,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Botón para agregar otros productos de la carta
            OutlinedButton(
                onClick = { mostrarSelectorProductos = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = NaranjaTermacota),
                border = BorderStroke(1.5.dp, NaranjaTermacota)
            ) {
                Text("+ Agregar productos de la carta", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Resumen de nuevo total y demora estimada
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = SuperficieCartaOscura
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                            text = "$${String.format(Locale.US, "%.2f", totalCalculado)}",
                            color = NaranjaTermacota,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Demora estimada:",
                            color = TextoSecundario,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "$tiempoEstimadoTotal minutos",
                            color = TextoSecundario,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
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
                        itemsModificados = itemsEditados,
                        tiempoEstimadoMin = tiempoEstimadoTotal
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
                border = BorderStroke(1.dp, ErrorRojo)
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

/**
 * Modal interactivo para seleccionar y agregar productos de la carta completa (Punto 13).
 */
@Composable
private fun ModalSelectorCarta(
    platos: List<Plato>,
    bebidas: List<Bebida>,
    itemsActuales: List<ItemPedido>,
    onAgregarOIncrementar: (id: String, tipo: String, nombre: String, precio: Double) -> Unit,
    onCerrar: () -> Unit
) {
    var pestaña by remember { mutableIntStateOf(0) } // 0: Todos, 1: Comidas, 2: Bebidas, 3: Postres
    var textoBusqueda by remember { mutableStateOf("") }

    val palabrasClavePostre = listOf("postre", "torta", "flan", "helado", "dulce", "brownie", "tiramisu", "cheesecake", "volcan", "panqueque", "chocotorta", "budin")
    val esPostre: (Plato) -> Boolean = { p ->
        val t = (p.nombre + " " + p.descripcion).lowercase()
        palabrasClavePostre.any { t.contains(it) }
    }

    val comidas = remember(platos) { platos.filter { !esPostre(it) } }
    val postres = remember(platos) { platos.filter { esPostre(it) } }

    val listaFiltrada = remember(pestaña, textoBusqueda, platos, bebidas, comidas, postres) {
        val q = textoBusqueda.trim().lowercase()
        when (pestaña) {
            1 -> comidas.filter { q.isEmpty() || it.nombre.lowercase().contains(q) || it.descripcion.lowercase().contains(q) }
                .map { SelectorItem(it.id, "plato", it.nombre, it.descripcion, it.precio, it.foto1Url, it.tiempoElaboracionMin) }
            2 -> bebidas.filter { q.isEmpty() || it.nombre.lowercase().contains(q) || it.descripcion.lowercase().contains(q) }
                .map { SelectorItem(it.id, "bebida", it.nombre, it.descripcion, it.precio, it.foto1Url, it.tiempoElaboracionMin) }
            3 -> postres.filter { q.isEmpty() || it.nombre.lowercase().contains(q) || it.descripcion.lowercase().contains(q) }
                .map { SelectorItem(it.id, "plato", it.nombre, it.descripcion, it.precio, it.foto1Url, it.tiempoElaboracionMin) }
            else -> {
                val pList = platos.filter { q.isEmpty() || it.nombre.lowercase().contains(q) || it.descripcion.lowercase().contains(q) }
                    .map { SelectorItem(it.id, "plato", it.nombre, it.descripcion, it.precio, it.foto1Url, it.tiempoElaboracionMin) }
                val bList = bebidas.filter { q.isEmpty() || it.nombre.lowercase().contains(q) || it.descripcion.lowercase().contains(q) }
                    .map { SelectorItem(it.id, "bebida", it.nombre, it.descripcion, it.precio, it.foto1Url, it.tiempoElaboracionMin) }
                pList + bList
            }
        }
    }

    Dialog(
        onDismissRequest = onCerrar,
        properties = DialogProperties(decorFitsSystemWindows = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .imePadding(),
            shape = RoundedCornerShape(16.dp),
            color = SuperficieCarta,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Cabecera del modal
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Agregar a la comanda",
                        color = MarronOscuro,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onCerrar, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Cerrar", tint = MarronOscuro)
                    }
                }

                // Buscador rápido
                OutlinedTextField(
                    value = textoBusqueda,
                    onValueChange = { textoBusqueda = it },
                    placeholder = { Text("Buscar plato o bebida...", fontSize = 13.sp, color = TextoSecundario) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextoSecundario) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NaranjaTermacota,
                        unfocusedBorderColor = Contorno
                    )
                )

                // Pestañas
                TabRow(
                    selectedTabIndex = pestaña,
                    containerColor = SuperficieCartaOscura,
                    contentColor = MarronOscuro,
                    divider = {}
                ) {
                    Tab(
                        selected = pestaña == 0,
                        onClick = { pestaña = 0 },
                        text = { Text("Todos", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                    )
                    Tab(
                        selected = pestaña == 1,
                        onClick = { pestaña = 1 },
                        text = { Text("Comidas", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                    )
                    Tab(
                        selected = pestaña == 2,
                        onClick = { pestaña = 2 },
                        text = { Text("Bebidas", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                    )
                    Tab(
                        selected = pestaña == 3,
                        onClick = { pestaña = 3 },
                        text = { Text("Postres", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                    )
                }

                // Lista scrolleable de productos
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (listaFiltrada.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No se encontraron productos", color = TextoSecundario, fontSize = 14.sp)
                            }
                        }
                    } else {
                        items(listaFiltrada, key = { it.id }) { item ->
                            val cantidadYaAgregada = itemsActuales.firstOrNull { it.productoId == item.id }?.cantidad ?: 0
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = FondoApp,
                                border = BorderStroke(1.dp, BeigeTostado),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Miniatura
                                    AsyncImage(
                                        model = obtenerModeloImagen(sanitizarUrlFoto(item.fotoUrl, item.nombre)),
                                        contentDescription = item.nombre,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                        contentScale = ContentScale.Crop
                                    )

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.nombre,
                                            fontWeight = FontWeight.Bold,
                                            color = MarronOscuro,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = item.descripcion,
                                            fontSize = 11.sp,
                                            color = TextoSecundario,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "$${String.format(Locale.US, "%.2f", item.precio)}",
                                                color = NaranjaTermacota,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "~${item.tiempoMin}m",
                                                color = TextoSecundario,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }

                                    // Botón agregar o contador
                                    Column(horizontalAlignment = Alignment.End) {
                                        Button(
                                            onClick = {
                                                onAgregarOIncrementar(item.id, item.tipo, item.nombre, item.precio)
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = BotonPrimario,
                                                contentColor = TextoSobreBoton
                                            ),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Text("+ Sumar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                        if (cantidadYaAgregada > 0) {
                                            Text(
                                                text = "En pedido: $cantidadYaAgregada",
                                                color = ExitoVerde,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Botón cerrar / listo
                Button(
                    onClick = onCerrar,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BotonPrimario, contentColor = TextoSobreBoton)
                ) {
                    Text("Listo / Ver comanda", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }
}

private data class SelectorItem(
    val id: String,
    val tipo: String,
    val nombre: String,
    val descripcion: String,
    val precio: Double,
    val fotoUrl: String?,
    val tiempoMin: Int
)

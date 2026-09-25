package com.example.tfi.features.drinks.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.tfi.core.data.model.Bebida
import com.example.tfi.core.data.repository.BebidaRepository
import com.example.tfi.core.theme.*
import com.example.tfi.shared.components.BotonVolverAtras
import com.example.tfi.shared.components.ZoomableImageDialog
import kotlinx.coroutines.launch

// =====================================================
// MenuDrinksListScreen — Listado de bebidas
// - Header visualmente separado de las tarjetas (sin fusión)
// - Carrusel de fotos mostrando una imagen a la vez
// - Barra fija siempre visible: tiempo (producto más largo) e importe acumulado
// =====================================================

@Composable
fun MenuDrinksListScreen(
    onVolver: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var bebidas by remember { mutableStateOf<List<Bebida>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var cantidades by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }

    // Imagen que se quiere ver expandida (null = ninguna)
    var expandedImageUrl by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        coroutineScope.launch {
            try {
                bebidas = BebidaRepository.getActivas()
            } catch (e: Exception) {
                errorMsg = "Error al cargar las bebidas: ${e.message}"
            } finally {
                isLoading = false
            }
        }
    }

    // Cálculos de pedido acumulado
    val productosSeleccionados = bebidas.filter { (cantidades[it.id] ?: 0) > 0 }
    val tiempoMaximoPedido = productosSeleccionados.maxOfOrNull { it.tiempoElaboracionMin } ?: 0
    val totalAcumulado = productosSeleccionados.sumOf { it.precio * (cantidades[it.id] ?: 0) }
    val totalItems = productosSeleccionados.sumOf { cantidades[it.id] ?: 0 }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // --- Barra superior con sombra y borde (evita fusión con las tarjetas) ---
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
                color = SuperficieCarta,
                shadowElevation = 5.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BotonVolverAtras(onVolver = onVolver)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Carta de Bebidas",
                        color = MarronOscuro,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            HorizontalDivider(color = BeigeTostado.copy(alpha = 0.6f), thickness = 1.dp)

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = NaranjaTermacota,
                                modifier = Modifier.size(52.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Cargando bebidas...",
                                color = TextoSecundario,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                errorMsg != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = errorMsg!!,
                            color = ErrorRojo,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }

                bebidas.isEmpty() -> {
                    // Estado vacío con mensaje claro
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalBar,
                                contentDescription = null,
                                tint = BeigeTostado,
                                modifier = Modifier.size(72.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "No hay bebidas registradas aún",
                                color = MarronOscuro,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "El cantinero puede dar de alta nuevas bebidas desde su pantalla principal.",
                                color = TextoSecundario,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                else -> {
                    val paresBebidas = remember(bebidas) { bebidas.chunked(2) }
                    val verticalPagerState = rememberPagerState(pageCount = { paresBebidas.size })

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
                                contentPadding = PaddingValues(start = 14.dp, end = 26.dp, top = 34.dp, bottom = 34.dp),
                                pageSpacing = 8.dp
                            ) { page ->
                                val par = paresBebidas[page]
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    par.forEach { bebida ->
                                        BebidaCard(
                                            bebida = bebida,
                                            cantidad = cantidades[bebida.id] ?: 0,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f),
                                            onIncrementar = {
                                                val actual = cantidades[bebida.id] ?: 0
                                                cantidades = cantidades + (bebida.id to actual + 1)
                                            },
                                            onDecrementar = {
                                                val actual = cantidades[bebida.id] ?: 0
                                                if (actual > 1) {
                                                    cantidades = cantidades + (bebida.id to actual - 1)
                                                } else {
                                                    cantidades = cantidades - bebida.id
                                                }
                                            },
                                            onFotoClick = { url -> expandedImageUrl = url }
                                        )
                                    }
                                }
                            }

                            // Flechita arriba
                            if (paresBebidas.size > 1 && verticalPagerState.currentPage > 0) {
                                Surface(
                                    onClick = {
                                        coroutineScope.launch { verticalPagerState.animateScrollToPage(verticalPagerState.currentPage - 1) }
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
                            if (paresBebidas.size > 1 && verticalPagerState.currentPage < paresBebidas.size - 1) {
                                Surface(
                                    onClick = {
                                        coroutineScope.launch { verticalPagerState.animateScrollToPage(verticalPagerState.currentPage + 1) }
                                    },
                                    shape = CircleShape,
                                    color = SuperficieCartaOscura.copy(alpha = 0.9f),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 4.dp)
                                        .size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Desplazar abajo",
                                        tint = MarronOscuro,
                                        modifier = Modifier.padding(2.dp)
                                    )
                                }
                            }
                        }

                        // Indicador de página tipo reel sutil
                        if (paresBebidas.size > 1) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SuperficieCartaOscura.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.5f))
                                ) {
                                    val desde = verticalPagerState.currentPage * 2 + 1
                                    val hasta = minOf((verticalPagerState.currentPage + 1) * 2, bebidas.size)
                                    Text(
                                        text = "$desde-$hasta de ${bebidas.size}",
                                        color = MarronOscuro,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // --- Sticky Bottom Bar: Siempre visible tiempo del pedido e importe acumulado ---
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                color = MarronOscuro,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Tiempo estimado (producto más largo del pedido)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "TIEMPO ESTIMADO",
                            color = BeigeTostado,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(text = "⏱", fontSize = 18.sp)
                            Text(
                                text = if (tiempoMaximoPedido > 0) "$tiempoMaximoPedido min (más largo)" else "0 min",
                                color = CremaClaro,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Aporte acumulado
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "TOTAL ACUMULADO ($totalItems u.)",
                            color = BeigeTostado,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "\$ ${"%.2f".format(totalAcumulado)}",
                            color = NaranjaTermacota,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Dialog para expandir foto
        expandedImageUrl?.let { url ->
            ZoomableImageDialog(
                imageUrl = url,
                onDismiss = { expandedImageUrl = null }
            )
        }
    }
}

@Composable
private fun BebidaCard(
    bebida: Bebida,
    cantidad: Int,
    modifier: Modifier = Modifier,
    onIncrementar: () -> Unit,
    onDecrementar: () -> Unit,
    onFotoClick: (String) -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SuperficieCarta,
        border = BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.7f)),
        shadowElevation = 3.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {

            // --- Carrusel de fotos (una a la vez) con indicador de puntos ---
            val fotosDisponibles = listOf(
                bebida.foto1Url, bebida.foto2Url, bebida.foto3Url
            ).filter { it.orEmpty().isNotBlank() }.filterNotNull()

            if (fotosDisponibles.isNotEmpty()) {
                val pagerState = rememberPagerState(pageCount = { fotosDisponibles.size })

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        val url = fotosDisponibles[page]
                        AsyncImage(
                            model = url,
                            contentDescription = "Foto ${page + 1} de ${bebida.nombre}",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onFotoClick(url) },
                            contentScale = ContentScale.Crop
                        )
                    }

                    // Puntos indicadores para saber qué foto de las 3 se visualiza
                    if (fotosDisponibles.size > 1) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 4.dp)
                                .background(MarronOscuro.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(fotosDisponibles.size) { index ->
                                val activo = pagerState.currentPage == index
                                Box(
                                    modifier = Modifier
                                        .size(if (activo) 6.dp else 4.dp)
                                        .clip(CircleShape)
                                        .background(if (activo) NaranjaTermacota else CremaClaro.copy(alpha = 0.7f))
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            // --- Info de la bebida ---
            Text(
                text = bebida.nombre,
                color = MarronOscuro,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = bebida.descripcion,
                color = TextoSecundario,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))

            // --- Fila inferior: Precio, Tiempo y Controles de Pedido ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "\$ ${"%.2f".format(bebida.precio)}",
                        color = NaranjaTermacota,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "⏱ ${bebida.tiempoElaboracionMin} min de elaboración",
                        color = TextoSecundario,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Selector de cantidad para el pedido
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (cantidad > 0) {
                        IconButton(
                            onClick = onDecrementar,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(SuperficieCartaOscura)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "Quitar uno",
                                tint = MarronOscuro,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Text(
                            text = "$cantidad",
                            color = MarronOscuro,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }

                    IconButton(
                        onClick = onIncrementar,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(NaranjaTermacota)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Agregar al pedido",
                            tint = CremaClaro,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

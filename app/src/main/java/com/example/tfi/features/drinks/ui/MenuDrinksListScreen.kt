package com.example.tfi.features.drinks.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocalBar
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
import com.example.tfi.shared.components.ZoomableImageDialog
import kotlinx.coroutines.launch

// =====================================================
// MenuDrinksListScreen — Listado de bebidas
// Carga desde Supabase, cards con fotos expandibles,
// estado vacío y spinner de carga.
// =====================================================

@Composable
fun MenuDrinksListScreen(
    onVolver: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var bebidas by remember { mutableStateOf<List<Bebida>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // --- Barra superior ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SuperficieCartaOscura)
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onVolver) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = MarronOscuro
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Carta de Bebidas",
                    color = MarronOscuro,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = NaranjaTermacota,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Cargando bebidas...",
                                color = TextoSecundario,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                errorMsg != null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = errorMsg!!,
                            color = ErrorRojo,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }

                bebidas.isEmpty() -> {
                    // Estado vacío con mensaje claro
                    Box(
                        modifier = Modifier.fillMaxSize(),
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
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "El cantinero puede dar de alta nuevas bebidas desde su pantalla principal.",
                                color = TextoSecundario,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 16.dp)
                    ) {
                        items(bebidas) { bebida ->
                            BebidaCard(
                                bebida = bebida,
                                onFotoClick = { url -> expandedImageUrl = url }
                            )
                        }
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
    onFotoClick: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SuperficieCartaOscura,
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // --- Fila de fotos (hasta 3) ---
            val fotosDisponibles = listOf(
                bebida.foto1Url, bebida.foto2Url, bebida.foto3Url
            ).filter { it.orEmpty().isNotBlank() }.filterNotNull()

            if (fotosDisponibles.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    fotosDisponibles.forEach { url ->
                        AsyncImage(
                            model = url,
                            contentDescription = "Foto de ${bebida.nombre}",
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onFotoClick(url) },
                            contentScale = ContentScale.Crop
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // --- Info de la bebida ---
            Text(
                text = bebida.nombre,
                color = MarronOscuro,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = bebida.descripcion,
                color = TextoSecundario,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "⏱ ${bebida.tiempoElaboracionMin} min",
                    color = TextoSecundario,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "\$ ${"%.2f".format(bebida.precio)}",
                    color = NaranjaTermacota,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

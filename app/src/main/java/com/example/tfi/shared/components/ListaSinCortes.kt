package com.example.tfi.shared.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun <T> ListaSinCortes(
    elementos: List<T>,
    alturaMinima: Dp,
    alturaMaxima: Dp,
    modifier: Modifier = Modifier,
    espacio: Dp = 8.dp,
    contenido: @Composable (T) -> Unit
) {
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val minimaEfectiva = minOf(alturaMinima, maxHeight)
        val maxFilasEnPantalla = ((maxHeight + espacio) / (minimaEfectiva + espacio)).toInt().coerceAtLeast(1)
        val filasVisibles = minOf(elementos.size.coerceAtLeast(1), maxFilasEnPantalla)
        val alturaFila = ((maxHeight + espacio) / filasVisibles - espacio).coerceIn(minimaEfectiva, alturaMaxima)
        val alturaLista = alturaFila * filasVisibles + espacio * (filasVisibles - 1)
        val estado = rememberLazyListState()
        val hayScroll = elementos.size > filasVisibles

        LazyColumn(
            state = estado,
            flingBehavior = rememberSnapFlingBehavior(lazyListState = estado),
            modifier = Modifier
                .fillMaxWidth()
                .height(alturaLista)
                .barraDeScroll(estado),
            contentPadding = PaddingValues(end = if (hayScroll) 10.dp else 0.dp),
            verticalArrangement = Arrangement.spacedBy(espacio)
        ) {
            items(elementos) { elemento ->
                Box(modifier = Modifier
                    .fillMaxWidth()
                    .height(alturaFila)) {
                    contenido(elemento)
                }
            }
        }
    }
}

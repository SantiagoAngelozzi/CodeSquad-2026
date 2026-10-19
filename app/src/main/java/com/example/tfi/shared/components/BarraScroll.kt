package com.example.tfi.shared.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.example.tfi.core.theme.NaranjaTermacota

private fun DrawScope.dibujarBarra(color: Color, pulgarRelativo: Float, posicionRelativa: Float) {
    val alto = size.height
    val ancho = 4.dp.toPx()
    val pulgar = (alto * pulgarRelativo).coerceAtLeast(28.dp.toPx()).coerceAtMost(alto)
    val y = (alto - pulgar) * posicionRelativa.coerceIn(0f, 1f)
    val radio = CornerRadius(ancho / 2, ancho / 2)
    drawRoundRect(
        color = color.copy(alpha = 0.25f),
        topLeft = Offset(size.width - ancho, 0f),
        size = Size(ancho, alto),
        cornerRadius = radio
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(size.width - ancho, y),
        size = Size(ancho, pulgar),
        cornerRadius = radio
    )
}

fun Modifier.barraDeScroll(estado: ScrollState, color: Color = NaranjaTermacota): Modifier =
    drawWithContent {
        drawContent()
        if (estado.maxValue > 0) {
            val total = size.height + estado.maxValue
            dibujarBarra(color, size.height / total, estado.value.toFloat() / estado.maxValue)
        }
    }

fun Modifier.barraDeScroll(estado: LazyListState, color: Color = NaranjaTermacota): Modifier =
    drawWithContent {
        drawContent()
        val info = estado.layoutInfo
        val total = info.totalItemsCount
        val visibles = info.visibleItemsInfo.size
        if (visibles > 0 && total > visibles) {
            dibujarBarra(color, visibles.toFloat() / total, estado.firstVisibleItemIndex.toFloat() / (total - visibles))
        }
    }

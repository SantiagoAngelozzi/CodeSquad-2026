package com.example.tfi.shared.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Representación visual nítida y canónica de la bandera argentina.
 */
@Composable
fun BanderaArgentina(
    modifier: Modifier = Modifier,
    ancho: Dp = 32.dp,
    alto: Dp = 20.dp
) {
    val celeste = Color(0xFF75AADB)
    val blanco = Color.White
    val solOro = Color(0xFFF6B40E)
    val bordeGris = Color(0x33000000)

    Canvas(
        modifier = modifier
            .size(width = ancho, height = alto)
            .clip(RoundedCornerShape(3.dp))
            .border(0.5.dp, bordeGris, RoundedCornerShape(3.dp))
    ) {
        val franjaAlto = size.height / 3f

        // Franja superior (celeste)
        drawRect(
            color = celeste,
            topLeft = Offset(0f, 0f),
            size = Size(size.width, franjaAlto)
        )

        // Franja media (blanca)
        drawRect(
            color = blanco,
            topLeft = Offset(0f, franjaAlto),
            size = Size(size.width, franjaAlto)
        )

        // Franja inferior (celeste)
        drawRect(
            color = celeste,
            topLeft = Offset(0f, franjaAlto * 2f),
            size = Size(size.width, franjaAlto)
        )

        // Sol central
        val radioSol = franjaAlto * 0.38f
        val centro = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            color = solOro,
            radius = radioSol,
            center = centro
        )
    }
}

package com.example.tfi.shared.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Botón estandarizado de "Volver atrás" para todas las pantallas y menús.
 * Flecha negra hacia atrás según directiva unificada de UI.
 */
@Composable
fun BotonVolverAtras(
    onVolver: () -> Unit,
    modifier: Modifier = Modifier,
    colorIcono: Color = Color.Black
) {
    IconButton(
        onClick = onVolver,
        modifier = modifier.size(44.dp)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Volver atrás",
            tint = colorIcono,
            modifier = Modifier.size(26.dp)
        )
    }
}

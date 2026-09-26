package com.example.tfi.shared.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.tfi.core.theme.BeigeTostado
import com.example.tfi.shared.utils.obtenerModeloImagen

// =====================================================
// ZoomableImageDialog — Componente compartido
// Muestra una imagen a pantalla completa.
// Se usa al tocar una foto en el picker o en los listados.
// =====================================================

@Composable
fun ZoomableImageDialog(
    imageUrl: Any?, // Uri local o String URL remota
    onDismiss: () -> Unit
) {
    if (imageUrl == null) return

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f)),
            contentAlignment = Alignment.Center
        ) {
            // Imagen a pantalla completa
            AsyncImage(
                model = if (imageUrl is String) obtenerModeloImagen(imageUrl) else imageUrl,
                contentDescription = "Imagen expandida",
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.FillWidth
            )

            // Botón cerrar en esquina superior derecha
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(40.dp)
                    .background(
                        color = Color.Black.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(50)
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cerrar",
                    tint = BeigeTostado,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

package com.example.tfi.shared.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.tfi.R
import com.example.tfi.core.theme.*

// =====================================================
// CompanySpinner - CodeSquad TFI 2026
// Spinner/indicador de carga con logo de la empresa.
// Usar en TODAS las esperas (excluyente TFI).
// =====================================================

/**
 * Spinner de pantalla completa (bloquea interacción).
 * Mostrar durante cualquier operación asíncrona.
 *
 * @param visible          Controla si el spinner se muestra.
 * @param mensaje          Mensaje opcional bajo el logo (ej: "Iniciando sesión...").
 * @param onDismissRequest Callback opcional para cerrar el spinner (ej: presionar Atrás).
 */
@Composable
fun CompanySpinner(
    visible: Boolean,
    mensaje: String = "Por favor, esperá...",
    onDismissRequest: (() -> Unit)? = null,
) {
    if (!visible) return

    Dialog(
        onDismissRequest = { onDismissRequest?.invoke() },
        properties = DialogProperties(
            dismissOnBackPress = onDismissRequest != null,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(min = 280.dp, max = 340.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(SuperficieCarta)
                .padding(horizontal = 28.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            LogoAnimado(tamanio = 84.dp)

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = mensaje,
                color = MarronOscuro,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp
            )
        }
    }
}

/**
 * Versión inline del spinner (sin diálogo, para insertar en layouts).
 * Útil para indicar carga dentro de una sección de la pantalla.
 */
@Composable
fun CompanySpinnerInline(
    tamanio: Dp = 56.dp,
    mensaje: String? = null
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        LogoAnimado(tamanio = tamanio)
        if (mensaje != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = mensaje,
                color = TextoSecundario,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

// --- Componente interno del logo animado ---

@Composable
private fun LogoAnimado(tamanio: Dp) {
    // Animación de rotación continua del anillo exterior
    val rotacion by rememberInfiniteTransition(label = "rotacion").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing)
        ),
        label = "angulo"
    )

    // Animación de pulso del logo central
    val escala by rememberInfiniteTransition(label = "escala").animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulso"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(tamanio)
    ) {
        // Anillo exterior rotante (naranja terracota)
        Box(
            modifier = Modifier
                .size(tamanio)
                .rotate(rotacion)
                .clip(CircleShape)
                .background(
                    Brush.sweepGradient(
                        listOf(
                            NaranjaTermacota,
                            BeigeTostado,
                            NaranjaTermacota.copy(alpha = 0.2f)
                        )
                    )
                )
        )

        // Círculo interior (fondo crema, simula "hueco" del anillo)
        Box(
            modifier = Modifier
                .size(tamanio * 0.75f)
                .clip(CircleShape)
                .background(SuperficieCarta)
        )

        // Logo central animado (logo de Sabores)
        Box(
            modifier = Modifier
                .size(tamanio * 0.60f)
                .scale(escala)
                .clip(CircleShape)
                .background(MarronOscuro)
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo),
                contentDescription = "Logo Sabores",
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                contentScale = ContentScale.Fit
            )
        }
    }
}

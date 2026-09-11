package com.example.tfi.features.auth.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tfi.R
import com.example.tfi.core.theme.*
import kotlin.math.cos
import kotlin.math.sin

// =====================================================
// SpeedDialFab — Acceso rápido en círculo completo
// - FAB central con ícono de rayo
// - 7 perfiles dispuestos en círculo, equidistantes
// - Hover sutil con spring scale al presionar
// - Aparición escalonada desde el centro
// =====================================================

// Mismo color que el FAB pero ~20% más claro
private val NaranjaTermacotaClaro = Color(0xFFCF6A46)

// Radio del círculo de botones (dp)
private val RADIO = 90f

// Tamaño de cada botón radial (dp)  — debe caber en el Box
private val ITEM_SIZE = 48.dp

// Tamaño total del Box contenedor:
// (RADIO + mitad de ITEM) * 2 = (90 + 24) * 2 = 228 → usamos 232 con holgura
private val BOX_SIZE = 232.dp

@Composable
fun SpeedDialFab(
    onPerfilSeleccionado: (email: String, clave: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expandido by remember { mutableStateOf(false) }
    val perfiles = PerfilRapido.entries
    val n = perfiles.size  // 7

    // Rotación del ícono rayo (cerrado=0°, abierto=45°)
    val rotacion by animateFloatAsState(
        targetValue = if (expandido) 45f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "fabRot"
    )

    // Box de tamaño fijo que siempre reserva el espacio del círculo completo.
    // El FAB principal queda en el centro.
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(BOX_SIZE)
    ) {

        // ── Botones radiales ────────────────────────────────────
        perfiles.forEachIndexed { index, perfil ->

            // Ángulos distribuidos uniformemente en 360°.
            // Empezamos desde arriba (90°) y vamos en sentido horario.
            val anguloDeg = 90f - 360f * index.toFloat() / n.toFloat()
            val anguloRad = Math.toRadians(anguloDeg.toDouble())

            // Coordenadas desde el centro del Box (eje Y de pantalla = -sin)
            val xOffset = (cos(anguloRad) * RADIO).toFloat().dp
            val yOffset = (-sin(anguloRad) * RADIO).toFloat().dp

            // Animación escalonada por índice
            val delay = if (expandido) index * 30 else (n - 1 - index) * 18
            val dur   = if (expandido) 260 else 160

            val escala by animateFloatAsState(
                targetValue = if (expandido) 1f else 0f,
                animationSpec = tween(
                    durationMillis = dur,
                    delayMillis = delay,
                    easing = FastOutSlowInEasing
                ),
                label = "escala$index"
            )
            val alpha by animateFloatAsState(
                targetValue = if (expandido) 1f else 0f,
                animationSpec = tween(
                    durationMillis = dur,
                    delayMillis = delay,
                    easing = LinearEasing
                ),
                label = "alpha$index"
            )

            Box(
                modifier = Modifier
                    .offset(x = xOffset, y = yOffset)
                    .scale(escala)
                    .alpha(alpha),
                contentAlignment = Alignment.Center
            ) {
                RadialPerfilButton(
                    perfil = perfil,
                    onClick = {
                        expandido = false
                        onPerfilSeleccionado(perfil.emailPrueba, perfil.clavePrueba)
                    }
                )
            }
        }

        // ── FAB principal ───────────────────────────────────────
        FloatingActionButton(
            onClick = { expandido = !expandido },
            shape = CircleShape,
            containerColor = NaranjaTermacota,
            contentColor = CremaClaro,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 6.dp,
                pressedElevation = 10.dp
            )
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rapido),
                    contentDescription = if (expandido) "Cerrar menú" else "Acceso rápido",
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(rotacion),
                    tint = CremaClaro
                )
            }
        }
    }
}

// ── Botón circular individual ─────────────────────────────────────────────────
@Composable
private fun RadialPerfilButton(
    perfil: PerfilRapido,
    onClick: () -> Unit
) {
    var presionado by remember { mutableStateOf(false) }

    val escalaPress by animateFloatAsState(
        targetValue = if (presionado) 0.86f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "pressScale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        // Círculo del botón
        Box(
            modifier = Modifier
                .size(ITEM_SIZE)
                .scale(escalaPress)
                .clip(CircleShape)
                .background(NaranjaTermacotaClaro)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            presionado = true
                            tryAwaitRelease()
                            presionado = false
                        },
                        onTap = { onClick() }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = perfil.iconoRes),
                contentDescription = perfil.nombreVisible,
                modifier = Modifier.size(22.dp),
                tint = CremaClaro
            )
        }

        // Nombre debajo
        Text(
            text = perfil.nombreVisible,
            color = MarronOscuro,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            lineHeight = 10.sp,
            modifier = Modifier.widthIn(max = ITEM_SIZE + 6.dp)
        )
    }
}

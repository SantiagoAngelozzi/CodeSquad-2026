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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tfi.R
import com.example.tfi.core.theme.*
import kotlin.math.cos
import kotlin.math.sin

// =====================================================
// SpeedDialFab — Acceso rápido radial (Sprint 1)
// FAB con ícono de rayo que despliega los 7 perfiles
// en arco semicircular hacia arriba.
// - Botones circulares del mismo color del FAB, más claros
// - Hover sutil con escala al presionar
// - Aparición escalonada radial con spring
// =====================================================

// Color del FAB principal ligeramente más claro para los items radiales
private val NaranjaTermacotaClaro = Color(0xFFCF6A46)

/** Radio de la órbita de los botones radiales en dp */
private val RADIO_ORBITA = 112.dp

/** Tamaño de cada botón radial */
private val ITEM_SIZE = 52.dp

/** Ángulo de apertura del arco: de 150° a 30° (semicírculo superior) */
private const val ANGULO_INICIO = 150f
private const val ANGULO_FIN = 30f

@Composable
fun SpeedDialFab(
    onPerfilSeleccionado: (email: String, clave: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expandido by remember { mutableStateOf(false) }
    val perfiles = PerfilRapido.entries
    val n = perfiles.size

    // Rotación del ícono rayo (0° = cerrado, 45° = abierto)
    val rotacion by animateFloatAsState(
        targetValue = if (expandido) 45f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "fabRot"
    )

    // Box grande para que los items radiales no queden clippeados
    // El FAB está en el centro de este Box; items orbitan a su alrededor
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            // El wrapContentSize unbounded evita que los items salgan cortados
            .wrapContentSize(unbounded = true)
    ) {

        // ── Items radiales ──────────────────────────────────────
        perfiles.forEachIndexed { index, perfil ->

            // Ángulo de este item (en grados, luego a radianes)
            val anguloDeg = ANGULO_INICIO - (ANGULO_INICIO - ANGULO_FIN) *
                    index.toFloat() / (n - 1).toFloat()
            val anguloRad = Math.toRadians(anguloDeg.toDouble())

            // Posición relativa al centro (= centro del FAB)
            // Eje Y de pantalla invertido: para subir usamos -sin
            val xOffset: Dp = (cos(anguloRad) * RADIO_ORBITA.value).toFloat().dp
            val yOffset: Dp = (-sin(anguloRad) * RADIO_ORBITA.value).toFloat().dp

            // Animación escalonada: cada item aparece con delay progresivo
            val delayMs = if (expandido) index * 35 else (n - 1 - index) * 20
            val durMs = if (expandido) 280 else 180

            val escala by animateFloatAsState(
                targetValue = if (expandido) 1f else 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                    visibilityThreshold = 0.01f
                ).let {
                    // Usamos tween con delay para el escalonado
                    tween(
                        durationMillis = durMs,
                        delayMillis = delayMs,
                        easing = FastOutSlowInEasing
                    )
                },
                label = "escala$index"
            )

            val alpha by animateFloatAsState(
                targetValue = if (expandido) 1f else 0f,
                animationSpec = tween(
                    durationMillis = durMs,
                    delayMillis = delayMs,
                    easing = LinearEasing
                ),
                label = "alpha$index"
            )

            // El item se posiciona con offset desde el centro del Box (= centro del FAB)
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

        // ── FAB principal — ícono de rayo centrado ─────────────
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
            // Ícono centrado dentro del FAB
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rapido),
                    contentDescription = if (expandido) "Cerrar menú" else "Acceso rápido por perfil",
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(rotacion),
                    tint = CremaClaro
                )
            }
        }
    }
}

// ── Botón radial circular individual ─────────────────────────────────────────
@Composable
private fun RadialPerfilButton(
    perfil: PerfilRapido,
    onClick: () -> Unit
) {
    // Estado de press para el efecto hover sutil
    var presionado by remember { mutableStateOf(false) }
    val escalaPress by animateFloatAsState(
        targetValue = if (presionado) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "pressScale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                modifier = Modifier.size(24.dp),
                tint = CremaClaro
            )
        }

        // Etiqueta pequeña debajo del círculo
        Text(
            text = perfil.nombreVisible,
            color = MarronOscuro,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            lineHeight = 11.sp,
            maxLines = 2,
            modifier = Modifier.widthIn(max = ITEM_SIZE + 8.dp)
        )
    }
}

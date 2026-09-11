package com.example.tfi.features.auth.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tfi.R
import com.example.tfi.core.theme.*

// =====================================================
// SpeedDialFab — Acceso rápido por perfil (Sprint 1)
// Un FAB con ícono de rayo que al tocarlo despliega
// los 7 botones de perfil hacia arriba.
// Reemplaza la QuickAccessBar estática.
// =====================================================

/**
 * Botón de Acción Flotante expansivo (Speed Dial).
 * Uso: colocar en un Box con contentAlignment = Alignment.BottomCenter
 * o dentro del formulario de login como sección colapsable.
 *
 * @param onPerfilSeleccionado Callback con (email, clave) del perfil elegido.
 */
@Composable
fun SpeedDialFab(
    onPerfilSeleccionado: (email: String, clave: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expandido by remember { mutableStateOf(false) }

    // Rotación del ícono del FAB principal (0° cerrado, 45° abierto)
    val rotacion by animateFloatAsState(
        targetValue = if (expandido) 45f else 0f,
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = "fabRotacion"
    )

    val perfiles = PerfilRapido.entries

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // --- Opciones desplegadas (se muestran arriba del FAB) ---
        AnimatedVisibility(
            visible = expandido,
            enter = fadeIn(tween(200)) + slideInVertically(
                animationSpec = tween(250, easing = FastOutSlowInEasing),
                initialOffsetY = { it / 2 }
            ),
            exit = fadeOut(tween(150)) + slideOutVertically(
                animationSpec = tween(200),
                targetOffsetY = { it / 2 }
            )
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                perfiles.forEach { perfil ->
                    SpeedDialItem(
                        perfil = perfil,
                        onClick = {
                            expandido = false
                            onPerfilSeleccionado(perfil.emailPrueba, perfil.clavePrueba)
                        }
                    )
                }
            }
        }

        // --- FAB principal con ícono de rayo ---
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
            Icon(
                painter = painterResource(id = R.drawable.rapido),
                contentDescription = if (expandido) "Cerrar acceso rápido" else "Acceso rápido por perfil",
                modifier = Modifier
                    .size(26.dp)
                    .rotate(rotacion),
                tint = CremaClaro
            )
        }
    }
}

// --- Ítem individual del speed dial ---
@Composable
private fun SpeedDialItem(
    perfil: PerfilRapido,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50.dp))
            .background(SuperficieCartaOscura)
            .border(1.dp, BeigeTostado, RoundedCornerShape(50.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = NaranjaTermacota),
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Ícono de perfil
        Icon(
            painter = painterResource(id = perfil.iconoRes),
            contentDescription = perfil.nombreVisible,
            modifier = Modifier.size(22.dp),
            tint = MarronOscuro
        )
        // Nombre del perfil
        Text(
            text = perfil.nombreVisible,
            color = MarronOscuro,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

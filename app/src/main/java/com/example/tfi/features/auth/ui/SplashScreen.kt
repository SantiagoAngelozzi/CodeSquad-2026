package com.example.tfi.features.auth.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tfi.R
import com.example.tfi.core.theme.*
import com.example.tfi.services.audio.SoundPlayer
import kotlinx.coroutines.delay

// =====================================================
// SplashScreen - CodeSquad TFI 2026
// Splash con identidad de marca: degradado, logo,
// animaciones de entrada y barra de carga animada.
// =====================================================

@Composable
fun SplashScreen(
    onSplashFinished: () -> Unit
) {
    val context = LocalContext.current

    // --- Estados de animación ---
    var visible by remember { mutableStateOf(false) }
    var logoVisible by remember { mutableStateOf(false) }
    var tituloVisible by remember { mutableStateOf(false) }
    var subtituloVisible by remember { mutableStateOf(false) }
    var integrantesVisible by remember { mutableStateOf(false) }
    var progresoVisible by remember { mutableStateOf(false) }

    // Fade-in general suave
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 800),
        label = "splashFadeIn"
    )

    // Escala y alpha del logo
    val logoScale by animateFloatAsState(
        targetValue = if (logoVisible) 1f else 0.4f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "logoScale"
    )
    val logoAlpha by animateFloatAsState(
        targetValue = if (logoVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 500),
        label = "logoAlpha"
    )

    // Alpha del título
    val tituloAlpha by animateFloatAsState(
        targetValue = if (tituloVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 600),
        label = "tituloAlpha"
    )

    // Alpha del subtítulo
    val subtituloAlpha by animateFloatAsState(
        targetValue = if (subtituloVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 500),
        label = "subtituloAlpha"
    )

    // Alpha de los integrantes
    val integrantesAlpha by animateFloatAsState(
        targetValue = if (integrantesVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 700),
        label = "integrantesAlpha"
    )

    // Progreso de la barra de carga
    val progreso by animateFloatAsState(
        targetValue = if (progresoVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 2200, easing = LinearEasing),
        label = "progreso"
    )

    LaunchedEffect(Unit) {
        SoundPlayer.playLoginSound(context)
        visible = true
        logoVisible = true
        delay(400)
        tituloVisible = true
        delay(300)
        subtituloVisible = true
        progresoVisible = true
        delay(500)
        integrantesVisible = true
        delay(2000)
        onSplashFinished()
    }

    // --- Fondo con degradado de la marca ---
    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(alpha)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        NaranjaTermacota,
                        Color(0xFF8B2A10),
                        MarronOscuro
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(0f, Float.POSITIVE_INFINITY)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            // --- Logo con animación ---
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .scale(logoScale)
                    .alpha(logoAlpha)
                    .clip(RoundedCornerShape(28.dp))
                    .background(CremaClaro.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo),
                    contentDescription = "Logo del restaurante",
                    modifier = Modifier
                        .size(120.dp)
                        .clip(RoundedCornerShape(20.dp))
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // --- Nombre del restaurante ---
            Text(
                text = "Sabores",
                color = CremaClaro,
                fontSize = 42.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp,
                modifier = Modifier.alpha(tituloAlpha)
            )

            // --- Subtítulo ---
            Text(
                text = "Sistema de Gestión",
                color = BeigeTostado,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                fontStyle = FontStyle.Italic,
                letterSpacing = 1.sp,
                modifier = Modifier
                    .alpha(subtituloAlpha)
                    .padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(36.dp))

            // --- Barra de carga animada ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(subtituloAlpha),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LinearProgressIndicator(
                    progress = { progreso },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = BeigeTostado,
                    trackColor = CremaClaro.copy(alpha = 0.2f),
                    strokeCap = StrokeCap.Round
                )
            }

            Spacer(modifier = Modifier.height(36.dp))

            // --- Integrantes del equipo ---
            Column(
                modifier = Modifier.alpha(integrantesAlpha),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "CodeSquad · UTN Avellaneda · 2026",
                    color = CremaClaro.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                val integrantes = listOf(
                    "Santiago Angelozzi",
                    "Catriel Gatto",
                    "Luca Famozo",
                    "Tobías Schmidt"
                )
                integrantes.forEach { nombre ->
                    Text(
                        text = nombre,
                        color = BeigeTostado.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
    }
}
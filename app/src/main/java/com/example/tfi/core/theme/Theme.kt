package com.example.tfi.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

// =====================================================
// Tema global - CodeSquad TFI 2026
// SIN modo oscuro (excluyente del TFI).
// SIN colores dinámicos de Android 12+.
// Fondo: Crema. Texto: Marrón oscuro. Primario: Naranja terracota.
// =====================================================

private val SaboresColorScheme = lightColorScheme(
    primary          = NaranjaTermacota,
    onPrimary        = TextoSobreBoton,
    secondary        = BeigeTostado,
    onSecondary      = MarronOscuro,
    tertiary         = ExitoVerde,
    onTertiary       = CremaClaro,
    background       = FondoApp,
    onBackground     = TextoPrimario,
    surface          = SuperficieCarta,
    onSurface        = TextoPrimario,
    surfaceVariant   = BeigeTostado,
    onSurfaceVariant = TextoSecundario,
    outline          = Contorno,
    error            = ErrorRojo,
    onError          = CremaClaro
)

@Composable
fun SaboresTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SaboresColorScheme,
        typography  = TFITypography,
        content     = content
    )
}

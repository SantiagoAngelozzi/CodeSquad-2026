package com.example.tfi.features.auth.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tfi.core.theme.*

// =====================================================
// QuickAccessBar - CodeSquad TFI 2026
// Botonera de ingreso rápido por perfil.
// Excluyente TFI: NO usar combos, selects ni botones fijos.
// Todos los perfiles deben tener botón visible e identificable.
// =====================================================

/**
 * Perfil de usuario disponible para ingreso rápido.
 * Cada perfil tiene su emoji identificatorio y email de prueba precargado.
 */
enum class PerfilRapido(
    val nombreVisible: String,
    val emoji: String,
    val emailPrueba: String,
    val clavePrueba: String
) {
    DUENO(
        nombreVisible = "Dueño",
        emoji = "👑",
        emailPrueba = "dueno@codesquad.com",
        clavePrueba = "Dueno123!"
    ),
    SUPERVISOR(
        nombreVisible = "Supervisor",
        emoji = "🔑",
        emailPrueba = "supervisor@codesquad.com",
        clavePrueba = "Super123!"
    ),
    METRE(
        nombreVisible = "Mètre",
        emoji = "🤵",
        emailPrueba = "metre@codesquad.com",
        clavePrueba = "Metre123!"
    ),
    MOZO(
        nombreVisible = "Mozo",
        emoji = "🍽️",
        emailPrueba = "mozo@codesquad.com",
        clavePrueba = "Mozo1234!"
    ),
    COCINERO(
        nombreVisible = "Cocinero",
        emoji = "👨‍🍳",
        emailPrueba = "cocinero@codesquad.com",
        clavePrueba = "Cocin123!"
    ),
    CANTINERO(
        nombreVisible = "Cantinero",
        emoji = "🍹",
        emailPrueba = "cantinero@codesquad.com",
        clavePrueba = "Canti123!"
    ),
    CLIENTE(
        nombreVisible = "Cliente",
        emoji = "👤",
        emailPrueba = "cliente@codesquad.com",
        clavePrueba = "Clien123!"
    )
}

/**
 * Grilla de botones de ingreso rápido.
 * Al presionar un botón, devuelve el email y la clave del perfil
 * para autocompletar el formulario de login.
 *
 * @param onPerfilSeleccionado Callback con (email, clave) del perfil elegido.
 */
@Composable
fun QuickAccessBar(
    onPerfilSeleccionado: (email: String, clave: String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Acceso rápido por perfil",
            color = TextoSecundario,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                // Altura: 2 filas (4 + 3 perfiles)
                .heightIn(max = 200.dp),
            userScrollEnabled = false
        ) {
            items(PerfilRapido.entries) { perfil ->
                BotonPerfilRapido(
                    perfil = perfil,
                    onClick = {
                        onPerfilSeleccionado(perfil.emailPrueba, perfil.clavePrueba)
                    }
                )
            }
        }
    }
}

// --- Botón individual de perfil ---

@Composable
private fun BotonPerfilRapido(
    perfil: PerfilRapido,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SuperficieCarta)
            .border(1.5.dp, BeigeTostado, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = perfil.emoji,
            fontSize = 22.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = perfil.nombreVisible,
            color = MarronOscuro,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

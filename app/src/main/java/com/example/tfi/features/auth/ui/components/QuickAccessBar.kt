package com.example.tfi.features.auth.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tfi.R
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
    val iconoRes: Int,
    val emailPrueba: String,
    val clavePrueba: String
) {
    DUENO(
        nombreVisible = "Dueño",
        iconoRes = R.drawable.dueno,
        emailPrueba = "dueno@codesquad.com",
        clavePrueba = "Dueno123!"
    ),
    SUPERVISOR(
        nombreVisible = "Supervisor",
        iconoRes = R.drawable.supervisor,
        emailPrueba = "supervisor@codesquad.com",
        clavePrueba = "Super123!"
    ),
    METRE(
        nombreVisible = "Mètre",
        iconoRes = R.drawable.metre,
        emailPrueba = "metre@codesquad.com",
        clavePrueba = "Metre123!"
    ),
    MOZO(
        nombreVisible = "Mozo",
        iconoRes = R.drawable.mozo,
        emailPrueba = "mozo@codesquad.com",
        clavePrueba = "Mozo1234!"
    ),
    COCINERO(
        nombreVisible = "Cocinero",
        iconoRes = R.drawable.cocinero,
        emailPrueba = "cocinero@codesquad.com",
        clavePrueba = "Cocin123!"
    ),
    CANTINERO(
        nombreVisible = "Cantinero",
        iconoRes = R.drawable.cantinero,
        emailPrueba = "cantinero@codesquad.com",
        clavePrueba = "Canti123!"
    ),
    CLIENTE(
        nombreVisible = "Cliente",
        iconoRes = R.drawable.cliente,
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

        val perfiles = PerfilRapido.entries
        val filas = perfiles.chunked(4)

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            filas.forEach { fila ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    fila.forEach { perfil ->
                        Box(modifier = Modifier.weight(1f)) {
                            BotonPerfilRapido(
                                perfil = perfil,
                                onClick = {
                                    onPerfilSeleccionado(perfil.emailPrueba, perfil.clavePrueba)
                                }
                            )
                        }
                    }
                    repeat(4 - fila.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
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
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(TerracottaSuave)
            .border(1.5.dp, NaranjaTermacota.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = NaranjaTermacota),
                onClick = onClick
            )
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            painter = painterResource(id = perfil.iconoRes),
            contentDescription = perfil.nombreVisible,
            modifier = Modifier.size(28.dp),
            tint = NaranjaTermacota
        )
        Text(
            text = perfil.nombreVisible,
            color = MarronOscuro,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            lineHeight = 13.sp
        )
    }
}

package com.example.tfi.shared.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.tfi.core.theme.*
import com.example.tfi.shared.utils.VibrationHelper

// =====================================================
// CustomDialog - CodeSquad TFI 2026
// Diálogo personalizado para TODOS los mensajes y errores.
// ¡PROHIBIDO usar Alert, Toast o Dialog nativo!
// =====================================================

enum class TipoDialogo {
    ERROR,
    INFORMACION,
    EXITO,
    CONFIRMACION
}

/**
 * Diálogo de error/información totalmente personalizado.
 * Vibra automáticamente ante errores (requerimiento excluyente TFI).
 *
 * @param visible       Controla si el diálogo se muestra.
 * @param tipo          Tipo de diálogo (ERROR, INFORMACION, EXITO, CONFIRMACION).
 * @param titulo        Título del diálogo.
 * @param mensaje       Mensaje descriptivo.
 * @param textBotonOk   Texto del botón principal (por defecto "Aceptar").
 * @param textBotonCancel Texto del botón de cancelar (null = no mostrar).
 * @param onAceptar     Acción al presionar el botón principal.
 * @param onCancelar    Acción al presionar cancelar (null = no mostrar botón).
 */
@Composable
fun CustomDialog(
    visible: Boolean,
    tipo: TipoDialogo = TipoDialogo.INFORMACION,
    titulo: String,
    mensaje: String,
    textBotonOk: String = "Aceptar",
    textBotonCancel: String? = null,
    onAceptar: () -> Unit,
    onCancelar: (() -> Unit)? = null,
    iconoRecurso: Int? = null
) {
    val context = LocalContext.current

    // Vibra automáticamente cuando se muestra un diálogo de ERROR
    LaunchedEffect(visible, tipo) {
        if (visible && tipo == TipoDialogo.ERROR) {
            VibrationHelper.vibrarError(context)
        }
    }

    if (!visible) return

    val (colorBorde, colorIcono, icono) = when (tipo) {
        TipoDialogo.ERROR        -> Triple(ErrorRojo, ErrorRojo, "✕")
        TipoDialogo.EXITO        -> Triple(ExitoVerde, ExitoVerde, "✓")
        TipoDialogo.CONFIRMACION -> Triple(NaranjaTermacota, NaranjaTermacota, "?")
        TipoDialogo.INFORMACION  -> Triple(BeigeTostado, MarronOscuro, "i")
    }

    Dialog(
        onDismissRequest = { /* No se cierra tocando fuera */ },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        // Alto máximo acotado: si el mensaje es largo, scrollea y los botones quedan siempre visibles
        val altoMaximo = (LocalConfiguration.current.screenHeightDp * 0.85f).dp
        val scrollMensaje = rememberScrollState()

        Column(
            modifier = Modifier
                .heightIn(max = altoMaximo)
                .clip(RoundedCornerShape(16.dp))
                .background(SuperficieCarta)
                .border(2.dp, colorBorde, RoundedCornerShape(16.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // Ícono de tipo
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(colorIcono),
                contentAlignment = Alignment.Center
            ) {
                if (iconoRecurso != null) {
                    Icon(
                        painter = painterResource(id = iconoRecurso),
                        contentDescription = null,
                        tint = CremaClaro,
                        modifier = Modifier.size(32.dp)
                    )
                } else {
                    Text(
                        text = icono,
                        color = CremaClaro,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Título
            Text(
                text = titulo,
                color = MarronOscuro,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Mensaje (scrolleable, ocupa solo el espacio que sobra entre título y botones)
            Text(
                text = mensaje,
                color = TextoSecundario,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .barraDeScroll(scrollMensaje)
                    .verticalScroll(scrollMensaje)
                    .padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Botones
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (textBotonCancel != null)
                    Arrangement.spacedBy(12.dp)
                else
                    Arrangement.Center
            ) {
                // Botón cancelar (solo si se provee texto)
                if (textBotonCancel != null && onCancelar != null) {
                    OutlinedButton(
                        onClick = onCancelar,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MarronOscuro
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp, BeigeTostado
                        )
                    ) {
                        Text(
                            text = textBotonCancel,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Botón aceptar
                Button(
                    onClick = onAceptar,
                    modifier = if (textBotonCancel != null) Modifier.weight(1f)
                               else Modifier.fillMaxWidth(0.7f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (tipo == TipoDialogo.ERROR) ErrorRojo else NaranjaTermacota,
                        contentColor = CremaClaro
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = textBotonOk,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

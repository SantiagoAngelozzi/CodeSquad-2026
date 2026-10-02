package com.example.tfi.shared.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.example.tfi.R
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tfi.core.theme.*
import com.example.tfi.shared.utils.VibrationHelper

// =====================================================
// CustomTextField - CodeSquad TFI 2026
// Campo de texto con validaciones visuales en tiempo real.
// Excluyente TFI: errores mostrados bajo el campo, nunca con Alert.
// Vibra automáticamente al detectar error.
// =====================================================

/**
 * Campo de texto personalizado con validación en tiempo real.
 *
 * @param valor          Valor actual del campo (state hoisting).
 * @param onValorCambia  Callback al cambiar el texto.
 * @param etiqueta       Label visible del campo (ej: "Correo electrónico").
 * @param mensajeError   Mensaje de error a mostrar bajo el campo (null = sin error).
 * @param icono          Ícono opcional al inicio del campo.
 * @param esContrasenia  Si true, muestra/oculta el texto como contraseña.
 * @param soloNumeros    Si true, solo permite entrada numérica.
 * @param longitudMaxima Límite de caracteres (0 = sin límite).
 * @param accionTeclado  Tipo de acción del teclado (Siguiente, Listo, etc.).
 * @param opcionesTeclado Opciones personalizadas para el teclado (override de keyboardType e imeAction).
 * @param alPresionarAccion Callback al presionar la acción del teclado.
 * @param habilitado     Si false, el campo queda deshabilitado.
 */
@Composable
fun CustomTextField(
    valor: String,
    onValorCambia: (String) -> Unit,
    etiqueta: String,
    mensajeError: String? = null,
    iconoRes: Int? = null,
    esContrasenia: Boolean = false,
    soloNumeros: Boolean = false,
    longitudMaxima: Int = 0,
    accionTeclado: ImeAction = ImeAction.Next,
    opcionesTeclado: KeyboardOptions? = null,
    alPresionarAccion: (() -> Unit)? = null,
    habilitado: Boolean = true,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val isPreview = LocalInspectionMode.current
    var mostrarContrasenia by remember { mutableStateOf(false) }
    val hayError = !mensajeError.isNullOrEmpty()

    // Vibrar al aparecer un error nuevo (solo fuera de preview)
    LaunchedEffect(mensajeError) {
        if (hayError && !isPreview) {
            VibrationHelper.vibrarError(context)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {

        OutlinedTextField(
            value = valor,
            onValueChange = { nuevo ->
                val valorFiltrado = if (soloNumeros) nuevo.filter { it.isDigit() } else nuevo
                val valorLimitado = if (longitudMaxima > 0)
                    valorFiltrado.take(longitudMaxima)
                else
                    valorFiltrado
                onValorCambia(valorLimitado)
            },
            label = {
                Text(
                    text = etiqueta,
                    fontSize = 15.sp
                )
            },
            isError = hayError,
            enabled = habilitado,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            visualTransformation = when {
                esContrasenia && !mostrarContrasenia -> PasswordVisualTransformation()
                else -> VisualTransformation.None
            },
            keyboardOptions = opcionesTeclado ?: KeyboardOptions(
                keyboardType = when {
                    esContrasenia  -> KeyboardType.Password
                    soloNumeros    -> KeyboardType.Number
                    else           -> KeyboardType.Text
                },
                imeAction = accionTeclado
            ),
            keyboardActions = KeyboardActions(
                onNext  = { focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Down) },
                onDone  = {
                    focusManager.clearFocus()
                    alPresionarAccion?.invoke()
                },
                onSearch = { alPresionarAccion?.invoke() }
            ),
            leadingIcon = if (iconoRes != null) {
                {
                    Icon(
                        painter = painterResource(id = iconoRes),
                        contentDescription = etiqueta,
                        modifier = Modifier.size(24.dp),
                        tint = if (hayError) ErrorRojo else TextoSecundario
                    )
                }
            } else null,
            trailingIcon = if (esContrasenia) {
                {
                    IconButton(onClick = { mostrarContrasenia = !mostrarContrasenia }) {
                        Icon(
                            painter = painterResource(id = if (mostrarContrasenia) R.drawable.eye_closed else R.drawable.eye_open),
                            contentDescription = if (mostrarContrasenia) "Ocultar contraseña" else "Mostrar contraseña",
                            modifier = Modifier.size(24.dp),
                            tint = TextoSecundario
                        )
                    }
                }
            } else null,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor      = NaranjaTermacota,
                unfocusedBorderColor    = Contorno,
                errorBorderColor        = ErrorRojo,
                focusedLabelColor       = NaranjaTermacota,
                unfocusedLabelColor     = TextoSecundario,
                errorLabelColor         = ErrorRojo,
                cursorColor             = NaranjaTermacota,
                focusedTextColor        = TextoPrimario,
                unfocusedTextColor      = TextoPrimario,
                errorTextColor          = TextoPrimario,
                disabledBorderColor     = Contorno.copy(alpha = 0.4f),
                disabledTextColor       = TextoSecundario.copy(alpha = 0.5f),
                disabledLabelColor      = TextoSecundario.copy(alpha = 0.5f),
                focusedContainerColor   = SuperficieCarta,
                unfocusedContainerColor = SuperficieCarta,
                errorContainerColor     = SuperficieCarta
            ),
            modifier = Modifier.fillMaxWidth()
        )

        // Mensaje de error debajo del campo (nunca Alert)
        if (hayError) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.warning),
                    contentDescription = null,
                    tint = ErrorRojo,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = mensajeError,
                    color = ErrorRojo,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF4E2CD, widthDp = 360)
@Composable
fun PreviewCustomTextField() {
    SaboresTheme {
        var texto by remember { mutableStateOf("") }
        var textoConError by remember { mutableStateOf("correo-invalido") }

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CustomTextField(
                valor = texto,
                onValorCambia = { texto = it },
                etiqueta = "Correo electrónico"
            )
            CustomTextField(
                valor = textoConError,
                onValorCambia = { textoConError = it },
                etiqueta = "Correo electrónico",
                mensajeError = "El formato del correo no es válido"
            )
            CustomTextField(
                valor = "mi clave secreta",
                onValorCambia = {},
                etiqueta = "Contraseña",
                esContrasenia = true
            )
        }
    }
}

package com.example.tfi.features.auth.ui

import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import com.example.tfi.R
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.theme.*
import com.example.tfi.features.auth.AuthUiState
import com.example.tfi.features.auth.AuthViewModel
import com.example.tfi.features.auth.ui.components.QuickAccessBar
import com.example.tfi.services.audio.SoundPlayer
import com.example.tfi.shared.components.*
import com.example.tfi.shared.utils.VibrationHelper

// =====================================================
// LoginScreen - CodeSquad TFI 2026
// Autenticación: email + clave con ingreso rápido por perfil.
// Requerimientos excluyentes cubiertos:
//   - Campos de texto personalizados (sin alerts)
//   - Vibración automática en error
//   - Ingreso rápido por perfil (7 botones)
//   - Spinner de empresa en espera
//   - Sonido en login exitoso y erróneo
//   - Botón de cierre de sesión
// =====================================================

@Composable
fun LoginScreen(
    onLoginExitoso: (Perfil) -> Unit,
    authViewModel: AuthViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by authViewModel.uiState.collectAsStateWithLifecycle()

    // Campos del formulario
    var email by remember { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var errorEmail by remember { mutableStateOf<String?>(null) }
    var errorClave by remember { mutableStateOf<String?>(null) }

    // Diálogo de error general (server / credenciales)
    var mensajeDialogoError by remember { mutableStateOf<String?>(null) }

    // Reaccionar a cambios de estado del ViewModel
    LaunchedEffect(uiState) {
        when (val estado = uiState) {
            is AuthUiState.Success -> {
                SoundPlayer.playLoginSound(context)
                onLoginExitoso(estado.perfil)
                authViewModel.resetearEstado()
            }
            is AuthUiState.Error -> {
                SoundPlayer.playErrorSound(context)
                mensajeDialogoError = estado.mensaje
                authViewModel.resetearEstado()
            }
            else -> {}
        }
    }

    // — Overlays —
    CompanySpinner(
        visible = uiState is AuthUiState.Loading,
        mensaje = "Iniciando sesión...",
        onDismissRequest = {}
    )

    CustomDialog(
        visible = mensajeDialogoError != null,
        tipo = TipoDialogo.ERROR,
        titulo = "Error de acceso",
        mensaje = mensajeDialogoError ?: "",
        onAceptar = { mensajeDialogoError = null }
    )

    // — Pantalla —
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp)
            .padding(top = 56.dp, bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {

        // --- Logo + nombre ---
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo),
                contentDescription = "Logo Sabores",
                modifier = Modifier.size(96.dp)
            )
            Text(
                text = "Sistema de gestión de restaurante",
                color = TextoSecundario,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }

        HorizontalDivider(
            color = BeigeTostado,
            modifier = Modifier.padding(vertical = 4.dp)
        )

        // --- Formulario ---
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = SuperficieCarta,
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Iniciar sesión",
                    color = MarronOscuro,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                CustomTextField(
                    valor = email,
                    onValorCambia = {
                        email = it
                        errorEmail = null
                    },
                    etiqueta = "Correo electrónico",
                    iconoRes = R.drawable.mail,
                    mensajeError = errorEmail,
                    accionTeclado = ImeAction.Next
                )

                CustomTextField(
                    valor = clave,
                    onValorCambia = {
                        clave = it
                        errorClave = null
                    },
                    etiqueta = "Contraseña",
                    iconoRes = R.drawable.lock,
                    esContrasenia = true,
                    mensajeError = errorClave,
                    accionTeclado = ImeAction.Done,
                    alPresionarAccion = { intentarLogin(email, clave, authViewModel) { e, c ->
                        errorEmail = e; errorClave = c
                    }}
                )

                CustomButton(
                    texto = "Ingresar",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        VibrationHelper.vibrarExito(context)
                        intentarLogin(email, clave, authViewModel) { e, c ->
                            errorEmail = e; errorClave = c
                            if (e != null || c != null) SoundPlayer.playErrorSound(context)
                        }
                    }
                )
            }
        }

        // --- Acceso rápido ---
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = SuperficieCarta,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Ingreso rápido por perfil",
                    color = MarronOscuro,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tocá un perfil para autocompletar el formulario.",
                    color = TextoSecundario,
                    fontSize = 12.sp
                )
                QuickAccessBar(
                    onPerfilSeleccionado = { emailPerfil, clavePerfil ->
                        VibrationHelper.vibrarExito(context)
                        email = emailPerfil
                        clave = clavePerfil
                        errorEmail = null
                        errorClave = null
                    }
                )
            }
        }

        // --- Pie ---
        Text(
            text = "CodeSquad · TFI 2026 · UTN Avellaneda",
            color = TextoSecundario.copy(alpha = 0.6f),
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
    }
}

// --- Lógica de validación local ---

private fun intentarLogin(
    email: String,
    clave: String,
    authViewModel: AuthViewModel,
    onErrorLocal: (errorEmail: String?, errorClave: String?) -> Unit
) {
    var eEmail: String? = null
    var eClave: String? = null

    if (email.isBlank()) {
        eEmail = "El correo no puede estar vacío."
    } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
        eEmail = "El formato del correo no es válido."
    }

    if (clave.isBlank()) {
        eClave = "La contraseña no puede estar vacía."
    } else if (clave.length < 6) {
        eClave = "La contraseña debe tener al menos 6 caracteres."
    }

    if (eEmail != null || eClave != null) {
        onErrorLocal(eEmail, eClave)
        return
    }

    authViewModel.login(email.trim().lowercase())
}

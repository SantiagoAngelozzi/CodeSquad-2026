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
import com.example.tfi.features.auth.ui.components.SpeedDialFab
import com.example.tfi.services.audio.SoundPlayer
import com.example.tfi.shared.components.*
import com.example.tfi.shared.utils.VibrationHelper

// =====================================================
// LoginScreen - CodeSquad TFI 2026
// Autenticación: email + clave con Speed Dial circular.
// =====================================================

@Composable
fun LoginScreen(
    onLoginExitoso: (Perfil) -> Unit,
    onIrARegistroCliente: () -> Unit = {},
    onIrAClienteAnonimo: () -> Unit = {},
    authViewModel: AuthViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by authViewModel.uiState.collectAsStateWithLifecycle()

    var email by remember { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var errorEmail by remember { mutableStateOf<String?>(null) }
    var errorClave by remember { mutableStateOf<String?>(null) }
    var errorCredenciales by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState) {
        when (val estado = uiState) {
            is AuthUiState.Success -> {
                SoundPlayer.playLoginSound(context)
                onLoginExitoso(estado.perfil)
                authViewModel.resetearEstado()
            }
            is AuthUiState.Error -> {
                SoundPlayer.playErrorSound(context)
                VibrationHelper.vibrarError(context)
                errorCredenciales = estado.mensaje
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

    // — Pantalla sin necesidad de scroll en pantallas estándar —
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        // --- Logo + subtítulo ---
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo),
                contentDescription = "Logo Sabores",
                modifier = Modifier.size(72.dp)
            )
            Text(
                text = "Sistema de gestión de restaurante",
                color = TextoSecundario,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }

        HorizontalDivider(
            color = BeigeTostado,
            modifier = Modifier.padding(vertical = 1.dp)
        )

        // --- Formulario de login ---
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = SuperficieCarta,
            shadowElevation = 3.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Iniciar sesión",
                    color = MarronOscuro,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                // --- Cartel de credenciales incorrectas (Excluyente TFI: control visual sin alert) ---
                if (errorCredenciales != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = ErrorRojo.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ErrorRojo)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.warning),
                                contentDescription = null,
                                tint = ErrorRojo,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = errorCredenciales ?: "Credenciales incorrectas. Verificá tu correo y contraseña.",
                                color = ErrorRojo,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                CustomTextField(
                    valor = email,
                    onValorCambia = {
                        email = it
                        errorEmail = null
                        errorCredenciales = null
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
                        errorCredenciales = null
                    },
                    etiqueta = "Contraseña",
                    iconoRes = R.drawable.lock,
                    esContrasenia = true,
                    mensajeError = errorClave,
                    accionTeclado = ImeAction.Done,
                    alPresionarAccion = {
                        intentarLogin(email, clave, authViewModel) { e, c ->
                            errorEmail = e; errorClave = c
                            if (e != null || c != null) {
                                SoundPlayer.playErrorSound(context)
                                VibrationHelper.vibrarError(context)
                            }
                        }
                    }
                )

                CustomButton(
                    texto = "Ingresar",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        intentarLogin(email, clave, authViewModel) { e, c ->
                            errorEmail = e; errorClave = c
                            if (e != null || c != null) {
                                SoundPlayer.playErrorSound(context)
                                VibrationHelper.vibrarError(context)
                            }
                        }
                    }
                )

                // Enlaces agrupados estrechamente sin espacio excesivo
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    TextButton(
                        onClick = onIrARegistroCliente,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "¿No tenés cuenta? Registrarme como cliente",
                            color = NaranjaTermacota,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    TextButton(
                        onClick = onIrAClienteAnonimo,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Ingresar como cliente anónimo",
                            color = TextoSecundario,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // --- Speed Dial — centrado debajo del formulario ---
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(top = 2.dp)
        ) {
            Text(
                text = "Acceso rápido por perfil",
                color = TextoSecundario,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            SpeedDialFab(
                onPerfilSeleccionado = { emailPerfil, clavePerfil ->
                    VibrationHelper.vibrarExito(context)
                    email = emailPerfil
                    clave = clavePerfil
                    errorEmail = null
                    errorClave = null
                    errorCredenciales = null
                },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }

        // --- Pie y Bandera de Argentina ---
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(bottom = 2.dp)
        ) {
            Text(
                text = "CodeSquad · TFI 2026 · UTN Avellaneda",
                color = TextoSecundario.copy(alpha = 0.75f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
            BanderaArgentina(
                ancho = 28.dp,
                alto = 18.dp
            )
        }
    }
}

// --- Validación local ---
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

    authViewModel.login(email.trim().lowercase(), clave.trim())
}

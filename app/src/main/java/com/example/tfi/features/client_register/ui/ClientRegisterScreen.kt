package com.example.tfi.features.client_register.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.R
import com.example.tfi.core.theme.*
import com.example.tfi.features.client_register.ClientRegisterUiState
import com.example.tfi.features.client_register.ClientRegisterViewModel
import com.example.tfi.services.camera.CameraHelper
import com.example.tfi.shared.components.*
import com.example.tfi.shared.services.NotificationService
import com.example.tfi.shared.utils.VibrationHelper

/**
 * Pantalla de registro de cliente registrado (Punto 5).
 * Sigue el patrón visual estandarizado de ProductFormScreen.
 */
@Composable
fun ClientRegisterScreen(
    onVolver: () -> Unit,
    viewModel: ClientRegisterViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsState()

    var nombres by remember { mutableStateOf("") }
    var apellidos by remember { mutableStateOf("") }
    var dni by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var contrasenia by remember { mutableStateOf("") }
    var fotoUri by remember { mutableStateOf<Uri?>(null) }
    var mostrarCamara by remember { mutableStateOf(false) }
    var mostrarScanner by remember { mutableStateOf(false) }
    var captura by remember { mutableStateOf<ImageCapture?>(null) }
    var errores by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var dialogo by remember { mutableStateOf<Pair<TipoDialogo, String>?>(null) }

    BackHandler {
        onVolver()
    }

    val permisoCamara = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) mostrarCamara = true
        else dialogo = TipoDialogo.ERROR to "Necesitás permitir el uso de la cámara para tomar la foto."
    }

    fun validar(): Boolean {
        val nuevos = buildMap {
            if (nombres.isBlank()) put("nombres", "Los nombres son obligatorios.")
            if (apellidos.isBlank()) put("apellidos", "Los apellidos son obligatorios.")

            val dniLimpio = dni.trim()
            when {
                dniLimpio.isBlank() -> put("dni", "El DNI es obligatorio.")
                !dniLimpio.matches(Regex("\\d{7,8}")) -> put("dni", "El DNI debe tener 7 u 8 dígitos.")
            }

            val emailLimpio = email.trim()
            when {
                emailLimpio.isBlank() -> put("email", "El correo es obligatorio.")
                !emailLimpio.matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+\$")) -> put("email", "Ingresá un correo válido.")
            }

            when {
                contrasenia.isBlank() -> put("contrasenia", "La contraseña es obligatoria.")
                contrasenia.length < 6 -> put("contrasenia", "Debe tener al menos 6 caracteres.")
            }

            if (fotoUri == null) put("foto", "La foto personal es obligatoria.")
        }
        errores = nuevos
        if (nuevos.isNotEmpty()) {
            VibrationHelper.vibrarError(context)
            dialogo = TipoDialogo.ERROR to nuevos.values.first()
            return false
        }
        return true
    }

    LaunchedEffect(uiState) {
        when (val estado = uiState) {
            is ClientRegisterUiState.Success -> {
                NotificationService.notificarNuevoCliente(context, "$nombres $apellidos".trim())
                dialogo = TipoDialogo.EXITO to
                    "Tu registro quedó pendiente de aprobación. Un encargado revisará tus datos."
                viewModel.resetearEstado()
            }
            is ClientRegisterUiState.Error -> {
                dialogo = TipoDialogo.ERROR to estado.mensaje
                viewModel.resetearEstado()
            }
            else -> Unit
        }
    }

    CustomDialog(
        visible = dialogo != null,
        tipo = dialogo?.first ?: TipoDialogo.INFORMACION,
        titulo = if (dialogo?.first == TipoDialogo.EXITO) "Registro enviado" else "Revisá los datos",
        mensaje = dialogo?.second.orEmpty(),
        onAceptar = {
            val fueExito = dialogo?.first == TipoDialogo.EXITO
            dialogo = null
            if (fueExito) onVolver()
        }
    )

    if (mostrarScanner) {
        DniQrScannerModal(
            mode = ScanMode.DNI,
            onResult = { resultado ->
                when (resultado) {
                    is ScanResult.DniResult -> {
                        nombres = resultado.data.nombre
                        apellidos = resultado.data.apellido
                        dni = resultado.data.dni.filter(Char::isDigit)
                        errores = errores - "nombres" - "apellidos" - "dni"
                        mostrarScanner = false
                    }
                    ScanResult.UnrecognizedFormat -> {
                        dialogo = TipoDialogo.ERROR to "El código no corresponde a un DNI válido."
                        mostrarScanner = false
                    }
                    else -> Unit
                }
            },
            onDismiss = { mostrarScanner = false }
        )
    }

    if (mostrarCamara) {
        Dialog(
            onDismissRequest = { mostrarCamara = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(Modifier.fillMaxSize().background(MarronOscuro)) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { viewContext ->
                        PreviewView(viewContext).also { preview ->
                            CameraHelper.bindCamera(
                                context = viewContext,
                                lifecycleOwner = lifecycleOwner,
                                previewView = preview,
                                onImageCaptureReady = { captura = it }
                            )
                        }
                    }
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { mostrarCamara = false },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CremaClaro),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CremaClaro)
                    ) {
                        Text("Cancelar")
                    }
                    CustomButton(
                        texto = "Tomar foto",
                        modifier = Modifier.width(180.dp),
                        habilitado = captura != null,
                        onClick = {
                            captura?.let { imageCapture ->
                                CameraHelper.takePhoto(
                                    context = context,
                                    imageCapture = imageCapture,
                                    onSaved = { uri -> fotoUri = uri; mostrarCamara = false },
                                    onError = { dialogo = TipoDialogo.ERROR to "No se pudo tomar la foto. Intentá nuevamente." }
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(
                modifier = Modifier
                    .statusBarsPadding()
                    .height(8.dp)
            )

            // Cabecera estándar (patrón ProductFormScreen)
            Row(verticalAlignment = Alignment.CenterVertically) {
                BotonVolverAtras(onVolver = onVolver)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Registro de Cliente",
                    color = MarronOscuro,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // --- Foto personal destacada con preview ---
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(130.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(SuperficieCarta)
                        .border(2.dp, if (errores["foto"] != null) ErrorRojo else BeigeTostado, RoundedCornerShape(16.dp))
                        .clickable {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                mostrarCamara = true
                            } else {
                                permisoCamara.launch(Manifest.permission.CAMERA)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (fotoUri != null) {
                        val bitmap = remember(fotoUri) {
                            context.contentResolver.openInputStream(fotoUri!!)?.use(BitmapFactory::decodeStream)
                        }
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Foto personal",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.camera_outline),
                                contentDescription = "Icono cámara",
                                modifier = Modifier.size(42.dp),
                                tint = NaranjaTermacota
                            )
                            Text(
                                text = "Tomar foto",
                                color = MarronOscuro,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (errores["foto"] != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = errores["foto"]!!,
                        color = ErrorRojo,
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                CustomButton(
                    texto = if (fotoUri == null) "Capturar foto personal" else "Cambiar foto personal",
                    onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                            mostrarCamara = true
                        } else {
                            permisoCamara.launch(Manifest.permission.CAMERA)
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // --- Botón Escaneo QR DNI ---
            OutlinedButton(
                onClick = { mostrarScanner = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = NaranjaTermacota.copy(alpha = 0.70f)
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, NaranjaTermacota.copy(alpha = 0.45f))
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.camera_outline),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = NaranjaTermacota.copy(alpha = 0.70f)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Autocompletar con DNI (usa la cámara)",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = NaranjaTermacota.copy(alpha = 0.70f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // -- Campos del formulario --
            CustomTextField(
                valor = nombres,
                onValorCambia = { nombres = it; errores = errores - "nombres" },
                etiqueta = "Nombres",
                mensajeError = errores["nombres"],
                accionTeclado = ImeAction.Next
            )

            Spacer(modifier = Modifier.height(14.dp))

            CustomTextField(
                valor = apellidos,
                onValorCambia = { apellidos = it; errores = errores - "apellidos" },
                etiqueta = "Apellidos",
                mensajeError = errores["apellidos"],
                accionTeclado = ImeAction.Next
            )

            Spacer(modifier = Modifier.height(14.dp))

            CustomTextField(
                valor = dni,
                onValorCambia = { dni = it; errores = errores - "dni" },
                etiqueta = "Número de DNI",
                mensajeError = errores["dni"],
                soloNumeros = true,
                longitudMaxima = 8,
                accionTeclado = ImeAction.Next
            )

            Spacer(modifier = Modifier.height(14.dp))

            CustomTextField(
                valor = email,
                onValorCambia = { email = it; errores = errores - "email" },
                etiqueta = "Correo electrónico",
                iconoRes = R.drawable.mail,
                mensajeError = errores["email"],
                accionTeclado = ImeAction.Next
            )

            Spacer(modifier = Modifier.height(14.dp))

            CustomTextField(
                valor = contrasenia,
                onValorCambia = { contrasenia = it; errores = errores - "contrasenia" },
                etiqueta = "Contraseña",
                iconoRes = R.drawable.lock,
                esContrasenia = true,
                mensajeError = errores["contrasenia"],
                accionTeclado = ImeAction.Done
            )

            Spacer(modifier = Modifier.height(24.dp))

            // -- Botón Guardar / Registrarme --
            CustomButton(
                texto = "Registrarme",
                habilitado = uiState !is ClientRegisterUiState.Loading,
                onClick = {
                    if (validar()) {
                        val fotoBytes = fotoUri?.let { uri ->
                            try {
                                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            } catch (_: Exception) {
                                null
                            }
                        }
                        viewModel.registrarCliente(
                            context = context,
                            nombres = nombres,
                            apellidos = apellidos,
                            email = email,
                            contrasenia = contrasenia,
                            dni = dni,
                            fotoBytes = fotoBytes
                        )
                    }
                }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }

        CompanySpinner(
            visible = uiState is ClientRegisterUiState.Loading,
            mensaje = "Registrando solicitud..."
        )
    }
}
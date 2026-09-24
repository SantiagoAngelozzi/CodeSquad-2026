package com.example.tfi.features.client_register.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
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
import com.example.tfi.shared.utils.VibrationHelper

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
                dialogo = TipoDialogo.EXITO to
                    "Tu registro quedó pendiente de aprobación. Un encargado va a revisar tus datos."
                viewModel.resetearEstado()
            }
            is ClientRegisterUiState.Error -> {
                dialogo = TipoDialogo.ERROR to estado.mensaje
                viewModel.resetearEstado()
            }
            else -> Unit
        }
    }

    CompanySpinner(visible = uiState is ClientRegisterUiState.Loading, mensaje = "Registrando...")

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
                    modifier = Modifier.align(Alignment.BottomCenter).padding(24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TextButton(onClick = { mostrarCamara = false }) { Text("Cancelar") }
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BotonVolverAtras(onVolver = onVolver)
            Spacer(Modifier.width(4.dp))
            Text("Registrarme como cliente", color = MarronOscuro, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Text("Tu cuenta va a quedar pendiente de aprobación.", color = TextoSecundario, fontSize = 12.sp)

        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(14.dp),
            color = SuperficieCarta,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CustomTextField(nombres, { nombres = it; errores = errores - "nombres" }, "Nombres", errores["nombres"], longitudMaxima = 60, modifier = Modifier.weight(1f))
                    CustomTextField(apellidos, { apellidos = it; errores = errores - "apellidos" }, "Apellidos", errores["apellidos"], longitudMaxima = 60, modifier = Modifier.weight(1f))
                }
                CustomTextField(dni, { dni = it; errores = errores - "dni" }, "Número de DNI", errores["dni"], soloNumeros = true, longitudMaxima = 8)

                CustomButton("Leer DNI con cámara", modifier = Modifier.height(44.dp), onClick = { mostrarScanner = true })

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CustomTextField(email, { email = it; errores = errores - "email" }, "Correo electrónico", errores["email"], R.drawable.mail, modifier = Modifier.fillMaxWidth().height(76.dp))
                    CustomTextField(contrasenia, { contrasenia = it; errores = errores - "contrasenia" }, "Contraseña", errores["contrasenia"], R.drawable.lock, esContrasenia = true, accionTeclado = ImeAction.Done, modifier = Modifier.fillMaxWidth().height(76.dp))
                }

                Row(
                    modifier = Modifier.heightIn(min = 82.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CustomButton(
                            texto = if (fotoUri == null) "Tomar foto personal" else "Cambiar foto",
                            modifier = Modifier.height(44.dp),
                            onClick = {
                                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) mostrarCamara = true
                                else permisoCamara.launch(Manifest.permission.CAMERA)
                            }
                        )
                        errores["foto"]?.let { Text(it, color = ErrorRojo, fontSize = 11.sp) }
                    }
                    fotoUri?.let { uri ->
                        val bitmap = remember(uri) { context.contentResolver.openInputStream(uri)?.use(BitmapFactory::decodeStream) }
                        bitmap?.let {
                            Image(
                                bitmap = it.asImageBitmap(),
                                contentDescription = "Vista previa de la foto personal",
                                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp))
                            )
                        }
                    }
                }

                CustomButton(
                    texto = "Registrarme",
                    modifier = Modifier.height(44.dp),
                    habilitado = uiState !is ClientRegisterUiState.Loading,
                    onClick = {
                        if (validar()) {
                            viewModel.registrarCliente(
                                nombres = nombres,
                                apellidos = apellidos,
                                email = email,
                                contrasenia = contrasenia,
                                dni = dni,
                                fotoUrl = null // TODO: subir fotoUri a Supabase Storage y pasar la URL real cuando ese flujo esté listo
                            )
                        }
                    }
                )
            }
        }
    }
}
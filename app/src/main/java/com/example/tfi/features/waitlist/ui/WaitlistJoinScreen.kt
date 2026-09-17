package com.example.tfi.features.waitlist.ui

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.core.data.SessionManager
import com.example.tfi.core.theme.*
import com.example.tfi.features.waitlist.WaitlistUiState
import com.example.tfi.features.waitlist.WaitlistViewModel
import com.example.tfi.services.camera.CameraHelper
import com.example.tfi.shared.components.*
import com.example.tfi.shared.utils.VibrationHelper

/**
 * Punto 9: el cliente escanea el QR de ingreso al local y se anuncia
 * en la lista de espera. Si ya hay una sesión de cliente registrado
 * (SessionManager), se usa su nombre y su perfil_id automáticamente;
 * si no, se pide nombre + foto como cliente anónimo.
 */
@Composable
fun WaitlistJoinScreen(
    onVolver: () -> Unit,
    viewModel: WaitlistViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val usuarioActual by SessionManager.usuarioActual.collectAsState()

    var pasoActual by remember { mutableStateOf(if (usuarioActual != null) Paso.CONFIRMAR else Paso.ESCANEAR) }
    var nombreAnonimo by remember { mutableStateOf("") }
    var fotoUri by remember { mutableStateOf<Uri?>(null) }
    var mostrarCamara by remember { mutableStateOf(false) }
    var captura by remember { mutableStateOf<ImageCapture?>(null) }
    var errorNombre by remember { mutableStateOf<String?>(null) }
    var dialogo by remember { mutableStateOf<Pair<TipoDialogo, String>?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current

    val permisoCamara = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) mostrarCamara = true
        else dialogo = TipoDialogo.ERROR to "Necesitás permitir el uso de la cámara para tomar la foto."
    }

    LaunchedEffect(uiState) {
        when (val estado = uiState) {
            is WaitlistUiState.Success -> {
                dialogo = TipoDialogo.EXITO to "Listo, quedaste en la lista de espera. Esperá a que el metre te asigne una mesa."
                viewModel.resetearEstado()
            }
            is WaitlistUiState.Error -> {
                dialogo = TipoDialogo.ERROR to estado.mensaje
                viewModel.resetearEstado()
            }
            else -> Unit
        }
    }

    CompanySpinner(visible = uiState is WaitlistUiState.Loading, mensaje = "Anotándote en la lista...")

    CustomDialog(
        visible = dialogo != null,
        tipo = dialogo?.first ?: TipoDialogo.INFORMACION,
        titulo = if (dialogo?.first == TipoDialogo.EXITO) "¡Listo!" else "Revisá los datos",
        mensaje = dialogo?.second.orEmpty(),
        onAceptar = {
            val fueExito = dialogo?.first == TipoDialogo.EXITO
            dialogo = null
            if (fueExito) onVolver()
        }
    )

    if (pasoActual == Paso.ESCANEAR) {
        DniQrScannerModal(
            mode = ScanMode.QR,
            onResult = { resultado ->
                when (resultado) {
                    is ScanResult.QrText -> {
                        if (resultado.content == "INGRESO_LOCAL") {
                            pasoActual = if (usuarioActual != null) Paso.CONFIRMAR else Paso.FORMULARIO_ANONIMO
                        } else {
                            dialogo = TipoDialogo.ERROR to "Ese no es el código de ingreso al local."
                            onVolver()
                        }
                    }
                    else -> {
                        dialogo = TipoDialogo.ERROR to "No se reconoció el código escaneado."
                        onVolver()
                    }
                }
            },
            onDismiss = onVolver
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

    if (pasoActual != Paso.ESCANEAR) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(FondoApp)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onVolver, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) { Text("Volver") }
                Spacer(Modifier.width(4.dp))
                Text("Lista de espera", color = MarronOscuro, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }

            Surface(
                modifier = Modifier.fillMaxWidth().weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = SuperficieCarta,
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    if (pasoActual == Paso.CONFIRMAR && usuarioActual != null) {
                        Text("¡Hola, ${usuarioActual!!.nombres}!", color = MarronOscuro, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("Vas a quedar anotado con tu cuenta registrada.", color = TextoSecundario, fontSize = 13.sp)
                        CustomButton(
                            texto = "Unirme a la lista de espera",
                            modifier = Modifier.height(44.dp),
                            habilitado = uiState !is WaitlistUiState.Loading,
                            onClick = {
                                viewModel.anunciarse(
                                    nombre = usuarioActual!!.nombreCompleto,
                                    esAnonimo = false,
                                    perfilId = usuarioActual!!.id
                                )
                            }
                        )
                    } else {
                        Text("Ingresá como cliente anónimo", color = MarronOscuro, fontSize = 18.sp, fontWeight = FontWeight.Bold)

                        CustomTextField(
                            valor = nombreAnonimo,
                            onValorCambia = { nombreAnonimo = it; errorNombre = null },
                            etiqueta = "Tu nombre",
                            mensajeError = errorNombre,
                            longitudMaxima = 40
                        )

                        Row(
                            modifier = Modifier.heightIn(min = 82.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CustomButton(
                                texto = if (fotoUri == null) "Tomar una foto" else "Cambiar foto",
                                modifier = Modifier.weight(1f).height(44.dp),
                                onClick = {
                                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) mostrarCamara = true
                                    else permisoCamara.launch(Manifest.permission.CAMERA)
                                }
                            )
                            fotoUri?.let { uri ->
                                val bitmap = remember(uri) { context.contentResolver.openInputStream(uri)?.use(BitmapFactory::decodeStream) }
                                bitmap?.let {
                                    Image(
                                        bitmap = it.asImageBitmap(),
                                        contentDescription = "Vista previa",
                                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp))
                                    )
                                }
                            }
                        }

                        CustomButton(
                            texto = "Unirme a la lista de espera",
                            modifier = Modifier.height(44.dp),
                            habilitado = uiState !is WaitlistUiState.Loading,
                            onClick = {
                                if (nombreAnonimo.isBlank()) {
                                    errorNombre = "Ingresá tu nombre."
                                    VibrationHelper.vibrarError(context)
                                } else {
                                    viewModel.anunciarse(
                                        nombre = nombreAnonimo,
                                        esAnonimo = true,
                                        fotoUrl = null // TODO: subir a Storage cuando ese flujo esté listo
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

private enum class Paso { ESCANEAR, FORMULARIO_ANONIMO, CONFIRMAR }
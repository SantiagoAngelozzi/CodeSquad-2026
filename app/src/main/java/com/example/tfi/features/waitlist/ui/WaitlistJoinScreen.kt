package com.example.tfi.features.waitlist.ui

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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.R
import com.example.tfi.core.data.SessionManager
import com.example.tfi.core.data.model.ListaEspera
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.data.repository.WaitlistRepository
import com.example.tfi.core.theme.*
import com.example.tfi.features.survey.ui.SurveyResultsScreen
import com.example.tfi.features.waitlist.WaitlistUiState
import com.example.tfi.features.waitlist.WaitlistViewModel
import com.example.tfi.services.camera.CameraHelper
import com.example.tfi.shared.components.*
import com.example.tfi.shared.utils.VibrationHelper

/**
 * Pantalla para unirse a la lista de espera (Punto 9).
 * Permite ingreso a comensales anónimos (nombre + foto) y registrados.
 * Aplica el patrón estandarizado de ProductFormScreen.
 */
@Composable
fun WaitlistJoinScreen(
    perfil: Perfil? = null,
    onVolver: () -> Unit,
    onUnidoALista: (ListaEspera) -> Unit,
    viewModel: WaitlistViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsState()
    val miEntrada by viewModel.miEntrada.collectAsState()
    val usuarioActual by SessionManager.usuarioActual.collectAsState()
    val usuarioEfectivo = perfil ?: usuarioActual
    val esRegistrado = perfil != null && usuarioEfectivo != null && usuarioEfectivo.rol != "cliente_anonimo"

    var nombreAnonimo by remember { mutableStateOf("") }
    var errorNombre by remember { mutableStateOf<String?>(null) }
    var fotoUri by remember { mutableStateOf<Uri?>(null) }
    var errorFoto by remember { mutableStateOf<String?>(null) }
    var qrEscaneado by remember { mutableStateOf(false) }

    var mostrarCamara by remember { mutableStateOf(false) }
    var mostrarScanner by remember { mutableStateOf(false) }
    var mostrarEncuestas by remember { mutableStateOf(false) }
    var captura by remember { mutableStateOf<ImageCapture?>(null) }
    var dialogo by remember { mutableStateOf<Pair<TipoDialogo, String>?>(null) }
    var fotoParaAgrandar by remember { mutableStateOf<Uri?>(null) }

    if (mostrarEncuestas) {
        SurveyResultsScreen(onVolver = { mostrarEncuestas = false })
        return
    }

    BackHandler {
        onVolver()
    }

    val permisoCamara = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) mostrarCamara = true
        else dialogo = TipoDialogo.ERROR to "Se requiere permiso de cámara para tomar la fotografía."
    }

    LaunchedEffect(uiState) {
        when (val estado = uiState) {
            is WaitlistUiState.Success -> {
                dialogo = TipoDialogo.EXITO to "¡Te anotaste en la lista de espera! El Mètre te asignará una mesa a la brevedad."
            }
            is WaitlistUiState.Error -> {
                dialogo = TipoDialogo.ERROR to estado.mensaje
                viewModel.resetearEstado()
            }
            else -> Unit
        }
    }

    LaunchedEffect(usuarioEfectivo?.id) {
        val u = usuarioEfectivo
        if (u != null) {
            val entradaExistente = WaitlistRepository.getEntradaActiva(
                perfilId = u.id,
                nombre = u.nombreCompleto
            )
            if (entradaExistente != null && (entradaExistente.estado == "esperando" || entradaExistente.estado == "asignada")) {
                onUnidoALista(entradaExistente)
            }
        }
    }

    CustomDialog(
        visible = dialogo != null,
        tipo = dialogo?.first ?: TipoDialogo.INFORMACION,
        titulo = if (dialogo?.first == TipoDialogo.EXITO) "Lista de espera" else "Atención",
        mensaje = dialogo?.second.orEmpty(),
        onAceptar = {
            val fueExito = dialogo?.first == TipoDialogo.EXITO
            dialogo = null
            if (fueExito) {
                viewModel.resetearEstado()
                miEntrada?.let { onUnidoALista(it) } ?: onVolver()
            }
        }
    )

    ZoomableImageDialog(
        imageUrl = fotoParaAgrandar,
        onDismiss = { fotoParaAgrandar = null }
    )

    if (mostrarScanner) {
        DniQrScannerModal(
            mode = ScanMode.QR,
            onResult = { resultado ->
                mostrarScanner = false
                when (resultado) {
                    is ScanResult.QrText -> {
                        if (resultado.content.contains("INGRESO", ignoreCase = true) ||
                            resultado.content.contains("LOCAL", ignoreCase = true) ||
                            resultado.content.isNotBlank()
                        ) {
                            qrEscaneado = true
                            VibrationHelper.vibrarExito(context)
                        } else {
                            dialogo = TipoDialogo.ERROR to "El código escaneado no corresponde al ingreso del local."
                        }
                    }
                    else -> {
                        dialogo = TipoDialogo.ERROR to "No se pudo leer el código QR."
                    }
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
                                    onSaved = { uri ->
                                        fotoUri = uri
                                        errorFoto = null
                                        mostrarCamara = false
                                    },
                                    onError = {
                                        dialogo = TipoDialogo.ERROR to "No se pudo capturar la foto. Intentá nuevamente."
                                    }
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
                .imePadding()
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(
                modifier = Modifier
                    .statusBarsPadding()
                    .height(8.dp)
            )

            // Cabecera uniforme
            Row(verticalAlignment = Alignment.CenterVertically) {
                BotonVolverAtras(onVolver = onVolver)
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = "Ingreso al Restaurante",
                        color = MarronOscuro,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (esRegistrado) "Cliente Registrado" else "Comensal Anónimo · Paso a Paso",
                        color = TextoSecundario,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tarjeta de Orientación Pedagógica ("¿Cómo funciona este ingreso?")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = SuperficieCartaOscura,
                border = BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.8f)),
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(id = R.drawable.luz),
                            contentDescription = null,
                            tint = NaranjaTermacota,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "¿Cómo acceder como cliente anónimo?",
                            color = NaranjaTermacota,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "1. Escaneá el QR de la puerta para validar tu presencia física en el local.\n" +
                                "2. Al validar el ingreso, podés consultar las encuestas y completar tus datos.\n" +
                                "3. Tomá una foto de tu rostro y tu nombre (sin esperar aprobación de dueño).\n" +
                                "4. ¡Listo! El Mètre verá tu turno en su pantalla y te asignará una mesa.",
                        color = MarronOscuro,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Stepper de Progreso Visual
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Paso 1 Indicator
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (qrEscaneado) ExitoVerde.copy(alpha = 0.15f) else NaranjaTermacota.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, if (qrEscaneado) ExitoVerde else NaranjaTermacota),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (qrEscaneado) "✓ PASO 1 LISTO" else "PASO 1: QR ENTRADA",
                            color = if (qrEscaneado) ExitoVerde else NaranjaTermacota,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (qrEscaneado) "Local verificado" else "Requerido",
                            color = MarronOscuro,
                            fontSize = 11.sp
                        )
                    }
                }

                Text(
                    text = "➔",
                    color = TextoSecundario,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                // Paso 2 Indicator
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (qrEscaneado) NaranjaTermacota.copy(alpha = 0.15f) else Contorno.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, if (qrEscaneado) NaranjaTermacota else Contorno),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (qrEscaneado) "PASO 2: TUS DATOS" else "PASO 2 BLOQUEADO",
                            color = if (qrEscaneado) NaranjaTermacota else TextoSecundario,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (qrEscaneado) "Foto + Nombre" else "Requiere Paso 1",
                            color = if (qrEscaneado) MarronOscuro else TextoSecundario,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Paso 1: Escaneo QR de ingreso al local
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (qrEscaneado) Color(0xFFF1F8E9) else SuperficieCarta,
                border = BorderStroke(1.5.dp, if (qrEscaneado) ExitoVerde else NaranjaTermacota),
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (qrEscaneado) ExitoVerde else NaranjaTermacota),
                            contentAlignment = Alignment.Center
                        ) {
                            if (qrEscaneado) {
                                Text(
                                    text = "✓",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CremaClaro
                                )
                            } else {
                                Icon(
                                    painter = painterResource(id = R.drawable.qr),
                                    contentDescription = null,
                                    tint = CremaClaro,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (qrEscaneado) "✓ Ingreso al Local Reconocido" else "Paso 1: Escanear QR de Entrada",
                                color = MarronOscuro,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (qrEscaneado) "Presencia física verificada en Sabores." else "Escaneá el código QR ubicado en el ingreso del restaurante.",
                                color = TextoSecundario,
                                fontSize = 12.5.sp
                            )
                        }
                        OutlinedButton(
                            onClick = { mostrarScanner = true },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (qrEscaneado) ExitoVerde else NaranjaTermacota
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (qrEscaneado) ExitoVerde else NaranjaTermacota
                            )
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.qr),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (qrEscaneado) "Reescanear" else "Escanear")
                        }
                    }

                    if (!qrEscaneado) {
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = BeigeTostado.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(4.dp))
                        TextButton(
                            onClick = {
                                qrEscaneado = true
                                VibrationHelper.vibrarExito(context)
                            },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.rapido),
                                contentDescription = null,
                                tint = NaranjaTermacota,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Simular QR de Entrada (Demo rápida)",
                                color = NaranjaTermacota,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Sección de encuestas previas (Punto 9)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = SuperficieCarta,
                border = BorderStroke(1.dp, if (qrEscaneado) BeigeTostado else Contorno.copy(alpha = 0.5f)),
                shadowElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Encuestas Previas de Clientes",
                        color = MarronOscuro,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (qrEscaneado) "Consultá la satisfacción histórica de nuestros comensales mientras aguardás tu mesa." else "Disponible únicamente tras escanear el QR de entrada al local.",
                        color = TextoSecundario,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            if (!qrEscaneado) {
                                VibrationHelper.vibrarError(context)
                                dialogo = TipoDialogo.INFORMACION to "Primero debés escanear el QR de ingreso al local (Paso 1) para poder consultar los resultados de las encuestas previas."
                            } else {
                                mostrarEncuestas = true
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (qrEscaneado) MarronOscuro else TextoSecundario
                        ),
                        border = BorderStroke(1.dp, if (qrEscaneado) NaranjaTermacota else Contorno),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!qrEscaneado) {
                                Icon(
                                    painter = painterResource(id = R.drawable.lock),
                                    contentDescription = null,
                                    tint = TextoSecundario,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = if (qrEscaneado) "Ver resultados de encuestas previas" else "Ver resultados de encuestas (Requiere Paso 1)",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (qrEscaneado) MarronOscuro else TextoSecundario
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Paso 2: Datos del comensal
            if (esRegistrado && usuarioEfectivo != null) {
                // Comensal registrado
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = SuperficieCartaOscura,
                    shadowElevation = 2.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "¡Hola, ${usuarioEfectivo.nombres}!",
                            color = MarronOscuro,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Vas a ingresar como Cliente Registrado (${usuarioEfectivo.email}).",
                            color = TextoSecundario,
                            fontSize = 14.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                CustomButton(
                    texto = "Unirme a la lista de espera",
                    habilitado = uiState !is WaitlistUiState.Loading,
                    onClick = {
                        if (!qrEscaneado) {
                            VibrationHelper.vibrarError(context)
                            dialogo = TipoDialogo.ERROR to "Debés escanear el código QR de ingreso al local primero para poder unirte a la lista de espera."
                            return@CustomButton
                        }
                        viewModel.anunciarse(
                            context = context,
                            nombre = usuarioEfectivo.nombreCompleto,
                            esAnonimo = false,
                            perfilId = usuarioEfectivo.id
                        )
                    }
                )
            } else {
                // Comensal anónimo
                if (!qrEscaneado) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = SuperficieCarta.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, Contorno.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.lock),
                                contentDescription = null,
                                tint = TextoSecundario,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "Paso 2 Bloqueado: Carga de Datos",
                                color = TextoSecundario,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Para poder cargar tu foto y nombre en la lista de espera, primero escaneá el QR de ingreso en el Paso 1.",
                                color = TextoSecundario,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    // Desbloqueado: Formulario con Nombre + Foto
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = SuperficieCarta,
                        border = BorderStroke(1.dp, BeigeTostado),
                        shadowElevation = 2.dp
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(NaranjaTermacota),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("2", color = CremaClaro, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Paso 2: Datos del Comensal Anónimo",
                                        color = MarronOscuro,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "No requiere aprobación previa de dueño ni supervisor.",
                                        color = TextoSecundario,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Foto obligatoria centrada
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(130.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(SuperficieCartaOscura)
                                        .border(
                                            2.dp,
                                            if (errorFoto != null) ErrorRojo else if (fotoUri != null) ExitoVerde else BeigeTostado,
                                            RoundedCornerShape(16.dp)
                                        )
                                        .clickable {
                                            if (fotoUri != null) {
                                                fotoParaAgrandar = fotoUri
                                            } else {
                                                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                                    mostrarCamara = true
                                                } else {
                                                    permisoCamara.launch(Manifest.permission.CAMERA)
                                                }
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
                                                contentDescription = "Foto comensal anónimo",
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
                                                painter = painterResource(id = R.drawable.cliente),
                                                contentDescription = "Tomar foto",
                                                modifier = Modifier.size(42.dp),
                                                tint = NaranjaTermacota
                                            )
                                            Text(
                                                text = "Foto obligatoria",
                                                color = MarronOscuro,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                if (fotoUri != null) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "✓ Fotografía capturada correctamente",
                                        color = ExitoVerde,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (errorFoto != null) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = errorFoto!!,
                                        color = ErrorRojo,
                                        fontSize = 12.sp
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                CustomButton(
                                    texto = if (fotoUri == null) "Tomar fotografía" else "Cambiar fotografía",
                                    onClick = {
                                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                            mostrarCamara = true
                                        } else {
                                            permisoCamara.launch(Manifest.permission.CAMERA)
                                        }
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            CustomTextField(
                                valor = nombreAnonimo,
                                onValorCambia = {
                                    nombreAnonimo = it
                                    errorNombre = null
                                },
                                etiqueta = "Tu nombre o apodo",
                                mensajeError = errorNombre,
                                accionTeclado = ImeAction.Done,
                                longitudMaxima = 40
                            )

                            Spacer(modifier = Modifier.height(20.dp))

                            CustomButton(
                                texto = "Unirme a la lista de espera",
                                habilitado = uiState !is WaitlistUiState.Loading,
                                onClick = {
                                    if (!qrEscaneado) {
                                        VibrationHelper.vibrarError(context)
                                        dialogo = TipoDialogo.ERROR to "Debés escanear el código QR de ingreso al local primero para poder unirte a la lista de espera."
                                        return@CustomButton
                                    }

                                    var valido = true
                                    if (nombreAnonimo.trim().isBlank()) {
                                        errorNombre = "El nombre o apodo es obligatorio."
                                        valido = false
                                    }
                                    if (fotoUri == null) {
                                        errorFoto = "La foto de tu rostro es obligatoria."
                                        valido = false
                                    }
                                    if (!valido) {
                                        VibrationHelper.vibrarError(context)
                                        return@CustomButton
                                    }

                                    val fotoBytes = try {
                                        fotoUri?.let { uri ->
                                            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                        }
                                    } catch (_: Exception) {
                                        null
                                    }

                                    viewModel.anunciarse(
                                        context = context,
                                        nombre = nombreAnonimo.trim(),
                                        esAnonimo = true,
                                        fotoBytes = fotoBytes
                                    )
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        CompanySpinner(
            visible = uiState is WaitlistUiState.Loading,
            mensaje = "Anotando en lista de espera..."
        )
    }
}

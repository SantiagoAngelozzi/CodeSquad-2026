package com.example.tfi.shared.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.res.painterResource
import com.example.tfi.R
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.tfi.services.camera.CameraHelper
import com.example.tfi.shared.utils.DniParser
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

/**
 * Modo de escaneo:
 *  - QR: código QR genérico (ingreso al local, mesa, propina, etc.) -> texto crudo.
 *  - DNI: código PDF417 del dorso del DNI -> se parsea con DniParser y se
 *    devuelven los datos ya separados, listos para autocompletar un formulario.
 */
sealed class ScanResult {
    data class QrText(val content: String) : ScanResult()
    data class DniResult(val data: DniParser.DniData) : ScanResult()
    data object UnrecognizedFormat : ScanResult()
}

enum class ScanMode { QR, DNI }

/**
 * Modal a pantalla completa con preview de cámara para escanear QR o DNI.
 *
 * Uso típico (ej. en AddEmployeeScreen):
 *
 *   var showScanner by remember { mutableStateOf(false) }
 *   if (showScanner) {
 *       DniQrScannerModal(
 *           mode = ScanMode.DNI,
 *           onResult = { result ->
 *               when (result) {
 *                   is ScanResult.DniResult -> { /* autocompletar campos */ }
 *                   else -> { /* mostrar error, ver CustomDialog cuando esté listo */ }
 *               }
 *               showScanner = false
 *           },
 *           onDismiss = { showScanner = false }
 *       )
 *   }
 */
@Composable
fun DniQrScannerModal(
    mode: ScanMode,
    onResult: (ScanResult) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    // Evita procesar el mismo código escaneado múltiples veces por frame
    var yaProcesado by remember { mutableStateOf(false) }
    var mensajeEstado by remember { mutableStateOf("Apuntá la cámara al código") }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF2B3A55))
        ) {
            if (hasCameraPermission) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)

                        val scanner = BarcodeScanning.getClient()

                        val analyzer = ImageAnalysis.Analyzer { imageProxy: ImageProxy ->
                            procesarFrame(
                                imageProxy = imageProxy,
                                scanner = scanner,
                                yaProcesado = yaProcesado,
                                marcarProcesado = { yaProcesado = true },
                                mode = mode,
                                onResult = onResult,
                                onEstado = { mensajeEstado = it }
                            )
                        }

                        CameraHelper.bindCamera(
                            context = ctx,
                            lifecycleOwner = lifecycleOwner,
                            previewView = previewView,
                            analyzer = analyzer
                        )

                        previewView
                    }
                )

                // Marco guía + mensaje de estado (sin usar Alert/Toast nativos)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color(0xCC2B3A55))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = if (mode == ScanMode.DNI) R.drawable.camera_outline else R.drawable.qr),
                            contentDescription = null,
                            tint = Color(0xFFF2A65A),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (mode == ScanMode.DNI) "Escaneando DNI (dorso)" else "Escaneando código QR",
                            color = Color(0xFFF2A65A),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = mensajeEstado,
                        color = Color(0xFFF5F5F5),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar", color = Color(0xFFF5F5F5))
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        "Necesitamos permiso de cámara para escanear.",
                        color = Color(0xFFF5F5F5)
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                        Text("Dar permiso")
                    }
                }
            }
        }
    }
}

private fun procesarFrame(
    imageProxy: ImageProxy,
    scanner: com.google.mlkit.vision.barcode.BarcodeScanner,
    yaProcesado: Boolean,
    marcarProcesado: () -> Unit,
    mode: ScanMode,
    onResult: (ScanResult) -> Unit,
    onEstado: (String) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage == null || yaProcesado) {
        imageProxy.close()
        return
    }

    val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

    scanner.process(inputImage)
        .addOnSuccessListener { barcodes: List<Barcode> ->
            val barcode = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
            val raw = barcode?.rawValue

            if (raw != null) {
                marcarProcesado()
                when (mode) {
                    ScanMode.QR -> onResult(ScanResult.QrText(raw))
                    ScanMode.DNI -> {
                        val parsed = DniParser.parse(raw)
                        if (parsed != null) {
                            onResult(ScanResult.DniResult(parsed))
                        } else {
                            onEstado("No se reconoció el formato del DNI. Probá de nuevo.")
                            onResult(ScanResult.UnrecognizedFormat)
                        }
                    }
                }
            }
        }
        .addOnFailureListener {
            onEstado("Error leyendo el código. Probá de nuevo.")
        }
        .addOnCompleteListener {
            imageProxy.close()
        }
}
package com.example.tfi.features.product_register.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.tfi.R
import com.example.tfi.core.theme.*
import com.example.tfi.services.camera.CameraHelper
import com.example.tfi.shared.components.ZoomableImageDialog

// =====================================================
// TripleImagePicker — Selector de 3 fotos obligatorias
// - Toca un slot vacío → modal tipo QR para cámara o galería
// - Toca una foto cargada → la ve expandida (fullscreen)
// - Botón rojo 'X' para borrar la foto seleccionada
// - Las 3 fotos son obligatorias para poder registrar
// =====================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripleImagePicker(
    fotos: List<Uri?>,
    onFotoSeleccionada: (index: Int, uri: Uri?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showOriginDialog by remember { mutableStateOf(false) }
    var selectedIndex by remember { mutableIntStateOf(0) }

    // Control de visor de cámara estilo QR integrado
    var mostrarCamaraEnVivo by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    // URI de la foto que se quiere ver expandida (null = cerrado)
    var expandedImageUri by remember { mutableStateOf<Any?>(null) }

    // Launcher de Galería
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onFotoSeleccionada(selectedIndex, uri)
        }
    }

    // Permiso de Cámara
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            mostrarCamaraEnVivo = true
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // --- Encabezado con indicador de completitud ---
        val fotosCompletas = fotos.filterNotNull().size
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Fotos del producto",
                color = MarronOscuro,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "$fotosCompletas / 3  (obligatorio)",
                color = if (fotosCompletas == 3) ExitoVerde else NaranjaTermacota,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (i in 0..2) {
                ImageBox(
                    uri = fotos.getOrNull(i),
                    numero = i + 1,
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f),
                    onClickVacio = {
                        selectedIndex = i
                        showOriginDialog = true
                    },
                    onClickExpandir = { uri ->
                        expandedImageUri = uri
                    },
                    onBorrar = {
                        onFotoSeleccionada(i, null)
                    }
                )
            }
        }
    }

    // --- Modal BottomSheet para elegir origen de foto ---
    if (showOriginDialog) {
        ModalBottomSheet(
            onDismissRequest = { showOriginDialog = false },
            containerColor = FondoApp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Foto ${selectedIndex + 1} — Seleccionar origen",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MarronOscuro
                )

                Button(
                    onClick = {
                        showOriginDialog = false
                        val hasPermission = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED

                        if (hasPermission) {
                            mostrarCamaraEnVivo = true
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = NaranjaTermacota)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.camera_outline),
                        contentDescription = null,
                        tint = CremaClaro,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Tomar Foto (Cámara)", color = CremaClaro)
                }

                Button(
                    onClick = {
                        showOriginDialog = false
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MarronOscuro)
                ) {
                    Text("Elegir de Galería", color = CremaClaro)
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // --- Visor de cámara en vivo con marco guía estilo escáner QR ---
    if (mostrarCamaraEnVivo) {
        Dialog(
            onDismissRequest = { mostrarCamaraEnVivo = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MarronOscuro)
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        PreviewView(ctx).also { preview ->
                            CameraHelper.bindCamera(
                                context = ctx,
                                lifecycleOwner = lifecycleOwner,
                                previewView = preview,
                                onImageCaptureReady = { capture -> imageCapture = capture }
                            )
                        }
                    }
                )

                // Marco guía central estilo lector QR
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(280.dp)
                            .border(
                                BorderStroke(3.dp, NaranjaTermacota),
                                shape = RoundedCornerShape(20.dp)
                            )
                    )
                }

                // Indicación superior
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 16.dp)
                        .background(MarronOscuro.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Foto ${selectedIndex + 1} de 3",
                        color = NaranjaTermacota,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Enfocá el producto dentro del recuadro",
                        color = CremaClaro,
                        fontSize = 13.sp
                    )
                }

                // Barra de captura inferior
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .background(MarronOscuro.copy(alpha = 0.88f))
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = { mostrarCamaraEnVivo = false }) {
                        Text("Cancelar", color = CremaClaro, fontSize = 16.sp)
                    }

                    // Botón disparador
                    IconButton(
                        onClick = {
                            imageCapture?.let { capture ->
                                CameraHelper.takePhoto(
                                    context = context,
                                    imageCapture = capture,
                                    onSaved = { uri ->
                                        onFotoSeleccionada(selectedIndex, uri)
                                        mostrarCamaraEnVivo = false
                                    },
                                    onError = {
                                        mostrarCamaraEnVivo = false
                                    }
                                )
                            }
                        },
                        modifier = Modifier
                            .size(68.dp)
                            .background(NaranjaTermacota, CircleShape)
                            .border(3.dp, CremaClaro, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = "Tomar foto",
                            tint = CremaClaro,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(60.dp))
                }
            }
        }
    }

    // --- Dialog para ver la foto expandida ---
    ZoomableImageDialog(
        imageUrl = expandedImageUri,
        onDismiss = { expandedImageUri = null }
    )
}

@Composable
private fun ImageBox(
    uri: Uri?,
    numero: Int,
    onClickVacio: () -> Unit,
    onClickExpandir: (Uri) -> Unit,
    onBorrar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SuperficieCartaOscura)
            .border(
                width = 2.dp,
                color = if (uri != null) NaranjaTermacota else BeigeTostado,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable {
                if (uri != null) {
                    onClickExpandir(uri)
                } else {
                    onClickVacio()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (uri != null) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = uri,
                    contentDescription = "Foto $numero del producto",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // Botón borrar foto (Esquina superior derecha)
                Surface(
                    onClick = onBorrar,
                    shape = CircleShape,
                    color = ErrorRojo.copy(alpha = 0.92f),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Borrar foto $numero",
                        tint = CremaClaro,
                        modifier = Modifier.padding(3.dp)
                    )
                }

                // Overlay con ícono de lupa (Esquina inferior derecha)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .size(22.dp)
                        .background(
                            color = MarronOscuro.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(6.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ZoomIn,
                        contentDescription = "Expandir foto",
                        tint = CremaClaro,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        } else {
            // Slot vacío — mostrar placeholder
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.AddAPhoto,
                    contentDescription = "Agregar foto $numero",
                    tint = NaranjaTermacota,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Foto $numero",
                    fontSize = 10.sp,
                    color = TextoSecundario,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

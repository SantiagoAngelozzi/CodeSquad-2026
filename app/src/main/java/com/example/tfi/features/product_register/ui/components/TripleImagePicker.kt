package com.example.tfi.features.product_register.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.tfi.core.theme.*
import com.example.tfi.shared.components.ZoomableImageDialog
import com.example.tfi.shared.utils.ImageFileProvider

// =====================================================
// TripleImagePicker — Selector de 3 fotos obligatorias
// - Toca un slot vacío → elige cámara o galería
// - Toca una foto cargada → la ve expandida (fullscreen)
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
    var showDialog by remember { mutableStateOf(false) }
    var selectedIndex by remember { mutableIntStateOf(0) }
    var currentCameraUri by remember { mutableStateOf<Uri?>(null) }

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

    // Launcher de Cámara
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && currentCameraUri != null) {
            onFotoSeleccionada(selectedIndex, currentCameraUri)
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
                        showDialog = true
                    },
                    onClickExpandir = { uri ->
                        expandedImageUri = uri
                    }
                )
            }
        }
    }

    // --- Diálogo para elegir origen de foto ---
    if (showDialog) {
        ModalBottomSheet(
            onDismissRequest = { showDialog = false },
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
                        showDialog = false
                        currentCameraUri = ImageFileProvider.getImageUri(context)
                        cameraLauncher.launch(currentCameraUri!!)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = NaranjaTermacota)
                ) {
                    Text("Tomar Foto (Cámara)", color = CremaClaro)
                }

                Button(
                    onClick = {
                        showDialog = false
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MarronOscuro)
                ) {
                    Text("Elegir de Galería", color = CremaClaro)
                }

                Spacer(modifier = Modifier.height(32.dp))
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
    onClick: () -> Unit = {},
    onClickVacio: () -> Unit,
    onClickExpandir: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (uri != null) SuperficieCartaOscura else SuperficieCartaOscura)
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
            // Foto cargada — mostrar imagen con icono de lupa
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = uri,
                    contentDescription = "Foto $numero del producto",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                // Overlay con ícono de expandir
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(24.dp)
                        .background(
                            color = MarronOscuro.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(6.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ZoomIn,
                        contentDescription = "Expandir foto",
                        tint = CremaClaro,
                        modifier = Modifier.size(16.dp)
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

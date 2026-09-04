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
import com.example.tfi.shared.utils.ImageFileProvider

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
        Text(
            text = "Fotos del producto (Al menos 1)",
            color = MarronOscuro,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (i in 0..2) {
                ImageBox(
                    uri = fotos.getOrNull(i),
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f),
                    onClick = {
                        selectedIndex = i
                        showDialog = true
                    }
                )
            }
        }
    }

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
                    text = "Seleccionar origen",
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
}

@Composable
private fun ImageBox(
    uri: Uri?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SuperficieCarta)
            .border(2.dp, if (uri != null) NaranjaTermacota else BeigeTostado, RoundedCornerShape(12.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (uri != null) {
            AsyncImage(
                model = uri,
                contentDescription = "Foto producto",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop // Excluyente: Asegura que la foto ocupe todo sin cortarse
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.AddAPhoto,
                    contentDescription = "Agregar foto",
                    tint = NaranjaTermacota,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Agregar",
                    fontSize = 10.sp,
                    color = TextoSecundario,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}


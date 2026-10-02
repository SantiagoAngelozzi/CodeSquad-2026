package com.example.tfi.features.tables.ui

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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import com.example.tfi.R
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.core.data.model.TipoMesa
import com.example.tfi.core.theme.*
import com.example.tfi.features.tables.TableUiState
import com.example.tfi.features.tables.TableViewModel
import com.example.tfi.services.camera.CameraHelper
import com.example.tfi.shared.components.*
import com.example.tfi.shared.utils.QrGenerator

private val tiposMesa = listOf(
    "Estándar" to TipoMesa.ESTANDAR.value,
    "VIP" to TipoMesa.VIP.value,
    "Movilidad reducida" to TipoMesa.MOVILIDAD_REDUCIDA.value
)

@Composable
fun AddTableScreen(
    onVolver: () -> Unit,
    viewModel: TableViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsState()

    var numeroTexto by remember { mutableStateOf("") }
    var comensalesTexto by remember { mutableStateOf("") }
    var tipoSeleccionado by remember { mutableStateOf<String?>(null) }
    var menuTipoAbierto by remember { mutableStateOf(false) }
    var fotoUri by remember { mutableStateOf<Uri?>(null) }
    var mesaCreadaParaQr by remember { mutableStateOf<Pair<Int, android.graphics.Bitmap>?>(null) }
    var mensajeDescargaQr by remember { mutableStateOf<String?>(null) }
    var mostrarCamara by remember { mutableStateOf(false) }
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
            val numero = numeroTexto.toIntOrNull()
            when {
                numeroTexto.isBlank() -> put("numero", "El número de mesa es obligatorio.")
                numero == null || numero <= 0 -> put("numero", "El número de mesa debe ser un entero positivo.")
            }
            val comensales = comensalesTexto.toIntOrNull()
            when {
                comensalesTexto.isBlank() -> put("comensales", "La cantidad de comensales es obligatoria.")
                comensales == null || comensales <= 0 -> put("comensales", "Debe ser un número mayor a cero.")
            }
            if (tipoSeleccionado == null) put("tipo", "Seleccioná el tipo de mesa.")
            if (fotoUri == null) put("foto", "La foto de la mesa es obligatoria.")
        }
        errores = nuevos
        if (nuevos.isNotEmpty()) {
            VibrationHelperCompat(context)
            dialogo = TipoDialogo.ERROR to nuevos.values.first()
            return false
        }
        return true
    }

    // Reacciona al resultado de la operación en el ViewModel
    LaunchedEffect(uiState) {
        when (val estado = uiState) {
            is TableUiState.Success -> {
                val num = numeroTexto.toIntOrNull() ?: 1
                val qr = QrGenerator.generar(QrGenerator.contenidoMesa(num))
                mesaCreadaParaQr = num to qr
                mensajeDescargaQr = null
                numeroTexto = ""; comensalesTexto = ""; tipoSeleccionado = null; fotoUri = null
                viewModel.resetearEstado()
            }
            is TableUiState.Error -> {
                dialogo = TipoDialogo.ERROR to estado.mensaje
                viewModel.resetearEstado()
            }
            else -> Unit
        }
    }

    CompanySpinner(visible = uiState is TableUiState.Loading, mensaje = "Guardando mesa...")

    // Modal con el código QR autogenerado y opción para descargar/imprimir
    mesaCreadaParaQr?.let { (numero, qrBitmap) ->
        Dialog(onDismissRequest = { mesaCreadaParaQr = null }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SuperficieCarta,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "¡Mesa N° $numero creada!",
                        color = MarronOscuro,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Código QR único autogenerado:",
                        color = TextoSecundario,
                        fontSize = 13.sp
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = androidx.compose.ui.graphics.Color.White,
                        shadowElevation = 2.dp,
                        modifier = Modifier.padding(2.dp)
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "Código QR Mesa $numero",
                            modifier = Modifier
                                .size(210.dp)
                                .padding(10.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = BeigeTostado.copy(alpha = 0.4f)
                    ) {
                        Text(
                            text = "MESA:$numero",
                            color = NaranjaTermacota,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                    }

                    if (mensajeDescargaQr != null) {
                        Text(
                            text = mensajeDescargaQr.orEmpty(),
                            color = ExitoVerde,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val guardado = QrGenerator.guardarQrEnGaleria(context, qrBitmap, "QR_Mesa_$numero")
                                mensajeDescargaQr = if (guardado) "¡QR guardado en tu galería!" else "Error al guardar el archivo"
                            },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MarronOscuro)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.qr),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Descargar QR")
                        }

                        Button(
                            onClick = {
                                mesaCreadaParaQr = null
                                mensajeDescargaQr = null
                            },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NaranjaTermacota,
                                contentColor = CremaClaro
                            )
                        ) {
                            Text("Aceptar", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    CustomDialog(
        visible = dialogo != null,
        tipo = dialogo?.first ?: TipoDialogo.INFORMACION,
        titulo = "Revisá los datos",
        mensaje = dialogo?.second.orEmpty(),
        onAceptar = { dialogo = null }
    )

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
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BotonVolverAtras(onVolver = onVolver)
            Spacer(Modifier.width(4.dp))
            Text("Agregar mesa", color = MarronOscuro, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Text("Cargá los datos de la nueva mesa del salón.", color = TextoSecundario, fontSize = 14.sp)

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
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CustomTextField(
                        valor = numeroTexto,
                        onValorCambia = { numeroTexto = it; errores = errores - "numero" },
                        etiqueta = "Número de mesa",
                        mensajeError = errores["numero"],
                        soloNumeros = true,
                        longitudMaxima = 3,
                        modifier = Modifier.weight(1f)
                    )
                    CustomTextField(
                        valor = comensalesTexto,
                        onValorCambia = { comensalesTexto = it; errores = errores - "comensales" },
                        etiqueta = "Cantidad comensales",
                        mensajeError = errores["comensales"],
                        soloNumeros = true,
                        longitudMaxima = 2,
                        modifier = Modifier.weight(1f)
                    )
                }

                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SuperficieCarta)
                            .border(1.dp, if (errores.containsKey("tipo")) ErrorRojo else BeigeTostado, RoundedCornerShape(12.dp))
                            .clickable { menuTipoAbierto = true }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val etiquetaTipo = tiposMesa.firstOrNull { it.second == tipoSeleccionado }?.first
                        Text(
                            etiquetaTipo ?: "Seleccionar tipo de mesa",
                            color = if (tipoSeleccionado == null) TextoSecundario else MarronOscuro,
                            modifier = Modifier.weight(1f),
                            fontSize = 14.sp
                        )
                        Text(if (menuTipoAbierto) "▲" else "▼", color = NaranjaTermacota, fontSize = 14.sp)
                    }
                    DropdownMenu(
                        expanded = menuTipoAbierto,
                        onDismissRequest = { menuTipoAbierto = false },
                        modifier = Modifier.fillMaxWidth().background(SuperficieCarta).border(1.dp, BeigeTostado, RoundedCornerShape(10.dp)),
                        containerColor = SuperficieCarta,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        tiposMesa.forEach { (etiqueta, valor) ->
                            DropdownMenuItem(
                                text = { Text(etiqueta, color = MarronOscuro, fontWeight = FontWeight.Medium) },
                                colors = MenuDefaults.itemColors(textColor = MarronOscuro),
                                onClick = { tipoSeleccionado = valor; errores = errores - "tipo"; menuTipoAbierto = false }
                            )
                        }
                    }
                }
                errores["tipo"]?.let { Text(it, color = ErrorRojo, fontSize = 11.sp) }

                // Contenedor central protagónico para la foto de la mesa (alargada hacia abajo)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (fotoUri != null) BlancoDetalle else BeigeTostado.copy(alpha = 0.25f))
                        .border(
                            width = 1.5.dp,
                            color = if (errores.containsKey("foto")) ErrorRojo else BeigeTostado,
                            shape = RoundedCornerShape(14.dp)
                        )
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
                                contentDescription = "Foto de la mesa",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = MarronOscuro.copy(alpha = 0.75f)
                            ) {
                                Text(
                                    "Cambiar foto",
                                    color = BlancoDetalle,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddAPhoto,
                                contentDescription = "Tomar foto",
                                tint = NaranjaTermacota,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                "Tocar para tomar foto de la mesa",
                                color = MarronOscuro,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                "Foto obligatoria",
                                color = TextoSecundario,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                errores["foto"]?.let { Text(it, color = ErrorRojo, fontSize = 11.sp) }

                Spacer(modifier = Modifier.weight(1f, fill = false))

                CustomButton(
                    texto = "Agregar mesa",
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    habilitado = uiState !is TableUiState.Loading,
                    onClick = {
                        if (validar()) {
                            viewModel.agregarMesa(
                                numero = numeroTexto.toInt(),
                                cantidadComensales = comensalesTexto.toInt(),
                                tipo = tipoSeleccionado!!
                            )
                        }
                    }
                )
            }
        }
    }
}

// Pequeño helper local para no depender de un import ambiguo de VibrationHelper aquí.
private fun VibrationHelperCompat(context: android.content.Context) {
    com.example.tfi.shared.utils.VibrationHelper.vibrarError(context)
}
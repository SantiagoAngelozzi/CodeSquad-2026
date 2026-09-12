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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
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

    // Vista previa del QR: se genera en vivo apenas el número es válido,
    // ANTES de guardar. Así se ve el requisito "generación automática"
    // funcionando de verdad, no solo al final.
    val numeroValido = numeroTexto.toIntOrNull()
    val qrPreview = remember(numeroValido) {
        numeroValido?.takeIf { it > 0 }?.let { QrGenerator.generar(QrGenerator.contenidoMesa(it)) }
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
                dialogo = TipoDialogo.EXITO to "La mesa se guardó correctamente, con su QR generado."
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

    CustomDialog(
        visible = dialogo != null,
        tipo = dialogo?.first ?: TipoDialogo.INFORMACION,
        titulo = if (dialogo?.first == TipoDialogo.EXITO) "Mesa creada" else "Revisá los datos",
        mensaje = dialogo?.second.orEmpty(),
        onAceptar = {
            val fueExito = dialogo?.first == TipoDialogo.EXITO
            dialogo = null
            if (fueExito) {
                // limpia el formulario para cargar otra mesa
                numeroTexto = ""; comensalesTexto = ""; tipoSeleccionado = null; fotoUri = null
            }
        }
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
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onVolver, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) { Text("Volver") }
            Spacer(Modifier.width(4.dp))
            Text("Agregar mesa", color = MarronOscuro, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Text("Cargá los datos de la nueva mesa del salón.", color = TextoSecundario, fontSize = 12.sp)

        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(14.dp),
            color = SuperficieCarta,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        etiqueta = "Cantidad de comensales",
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

                Row(
                    modifier = Modifier.heightIn(min = 82.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CustomButton(
                            texto = if (fotoUri == null) "Tomar foto de la mesa" else "Cambiar foto",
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
                                contentDescription = "Vista previa de la foto de la mesa",
                                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp))
                            )
                        }
                    }
                }

                // Vista previa del QR generado automáticamente para este número de mesa
                qrPreview?.let { bitmap ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("QR de la mesa (se genera solo)", color = TextoSecundario, fontSize = 12.sp)
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Código QR de la mesa $numeroTexto",
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(BlancoDetalle)
                                .padding(6.dp)
                        )
                    }
                }

                CustomButton(
                    texto = "Agregar",
                    modifier = Modifier.height(44.dp),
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
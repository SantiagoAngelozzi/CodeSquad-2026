package com.example.tfi.features.product_register.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.core.theme.*
import com.example.tfi.features.product_register.ProductRegisterViewModel
import com.example.tfi.features.product_register.ui.components.TripleImagePicker
import com.example.tfi.shared.components.*
import com.example.tfi.shared.utils.VibrationHelper
import kotlinx.coroutines.launch
import java.io.InputStream
import androidx.activity.compose.BackHandler

@Composable
fun ProductFormScreen(
    tipoProducto: String, // "plato" o "bebida"
    onVolver: () -> Unit,
    viewModel: ProductRegisterViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    BackHandler {
        onVolver()
    }

    // Helper para convertir Uri a ByteArray comprimido y optimizado para Supabase Storage
    val uriToByteArray: (Uri) -> ByteArray? = { uri ->
        try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            val bitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            if (bitmap != null) {
                val maxDim = 1024
                val ratio = Math.min(
                    maxDim.toFloat() / bitmap.width,
                    maxDim.toFloat() / bitmap.height
                )
                val finalBitmap = if (ratio < 1f) {
                    val w = (bitmap.width * ratio).toInt()
                    val h = (bitmap.height * ratio).toInt()
                    android.graphics.Bitmap.createScaledBitmap(bitmap, w, h, true)
                } else {
                    bitmap
                }

                val outputStream = java.io.ByteArrayOutputStream()
                finalBitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, outputStream)
                outputStream.toByteArray()
            } else {
                val rawStream: InputStream? = context.contentResolver.openInputStream(uri)
                val rawBytes = rawStream?.readBytes()
                rawStream?.close()
                rawBytes
            }
        } catch (e: Exception) {
            android.util.Log.e("ProductFormScreen", "Error comprimiendo imagen: ${e.message}", e)
            null
        }
    }

    // Efectos de error o éxito
    LaunchedEffect(state.errorMessage) {
        if (state.errorMessage != null) {
            VibrationHelper.vibrarErrorGrave(context)
        }
    }
    LaunchedEffect(state.successMessage) {
        if (state.successMessage != null) {
            VibrationHelper.vibrarExito(context)
            // Se podría agregar un CustomDialog de éxito y luego volver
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
            Spacer(modifier = Modifier
                .statusBarsPadding()
                .height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                com.example.tfi.shared.components.BotonVolverAtras(onVolver = onVolver)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Alta de ${tipoProducto.replaceFirstChar { it.uppercase() }}",
                    color = MarronOscuro,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Spacer(modifier = Modifier.height(18.dp))

            // -- Nombre --
            CustomTextField(
                valor = state.nombre,
                onValorCambia = { viewModel.updateField("nombre", it) },
                etiqueta = "Nombre del producto",
                mensajeError = state.validationResult.errorNombre,
                accionTeclado = ImeAction.Next
            )
            Spacer(modifier = Modifier.height(14.dp))

            // -- Descripción (Box espacioso para ingredientes y detalles) --
            CustomTextField(
                valor = state.descripcion,
                onValorCambia = { viewModel.updateField("descripcion", it) },
                etiqueta = "Descripción (Ingredientes, elaboración y detalles)",
                mensajeError = state.validationResult.errorDescripcion,
                singleLine = false,
                minLines = 5,
                maxLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 150.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))

            // -- Tiempos y Precio --
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    CustomTextField(
                        valor = state.tiempo,
                        onValorCambia = { viewModel.updateField("tiempo", it) },
                        etiqueta = "Minutos",
                        mensajeError = state.validationResult.errorTiempo,
                        opcionesTeclado = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    CustomTextField(
                        valor = state.precio,
                        onValorCambia = { viewModel.updateField("precio", it) },
                        etiqueta = "Precio ($)",
                        mensajeError = state.validationResult.errorPrecio,
                        opcionesTeclado = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done)
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))

            // -- Fotos --
            TripleImagePicker(
                fotos = state.fotos,
                onFotoSeleccionada = { index, uri -> viewModel.updateFoto(index, uri) }
            )
            if (state.validationResult.errorFotos != null) {
                Text(
                    text = state.validationResult.errorFotos!!,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp, start = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // -- Botón Guardar --
            CustomButton(
                texto = "Registrar",
                habilitado = !state.isLoading,
                onClick = {
                    viewModel.registrarProducto(tipoProducto, uriToByteArray)
                }
            )

            // Mensajes de error general
            if (state.errorMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = state.errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
            if (state.successMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = state.successMessage!!,
                    color = NaranjaTermacota,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // -- Spinner Obligatorio Excluyente --
        CompanySpinner(
            visible = state.isLoading,
            mensaje = "Registrando producto..."
        )
    }
}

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

    // Helper para convertir Uri a ByteArray (Requerido por Supabase Storage)
    val uriToByteArray: (Uri) -> ByteArray? = { uri ->
        try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            inputStream?.readBytes()
        } catch (e: Exception) {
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
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier
                .statusBarsPadding()
                .height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onVolver) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver", 
                        tint = MarronOscuro
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Alta de ${tipoProducto.replaceFirstChar { it.uppercase() }}",
                    color = MarronOscuro,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))

            // -- Nombre --
            CustomTextField(
                valor = state.nombre,
                onValorCambia = { viewModel.updateField("nombre", it) },
                etiqueta = "Nombre del producto",
                mensajeError = state.validationResult.errorNombre,
                accionTeclado = ImeAction.Next
            )
            Spacer(modifier = Modifier.height(16.dp))

            // -- Descripción (Box más grande para ingredientes y detalles) --
            CustomTextField(
                valor = state.descripcion,
                onValorCambia = { viewModel.updateField("descripcion", it) },
                etiqueta = "Descripción (Ingredientes, elaboración y detalles)",
                mensajeError = state.validationResult.errorDescripcion,
                singleLine = false,
                minLines = 4,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 115.dp)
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

            Spacer(modifier = Modifier.height(32.dp))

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
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = state.errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
            if (state.successMessage != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = state.successMessage!!,
                    color = NaranjaTermacota,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }

        // -- Spinner Obligatorio Excluyente --
        CompanySpinner(
            visible = state.isLoading,
            mensaje = "Registrando producto..."
        )
    }
}

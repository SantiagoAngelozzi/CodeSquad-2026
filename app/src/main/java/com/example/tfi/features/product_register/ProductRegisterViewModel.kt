package com.example.tfi.features.product_register

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tfi.core.data.SupabaseClient
import com.example.tfi.core.data.model.Bebida
import com.example.tfi.core.data.model.Plato
import com.example.tfi.core.data.repository.ProductRepository
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ProductRegisterState(
    val nombre: String = "",
    val descripcion: String = "",
    val tiempo: String = "",
    val precio: String = "",
    val fotos: List<Uri?> = listOf(null, null, null),
    val validationResult: ProductValidator.ValidationResult = ProductValidator.ValidationResult(),
    val isLoading: Boolean = false,
    val successMessage: String? = null,
    val errorMessage: String? = null
)

class ProductRegisterViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ProductRegisterState())
    val uiState: StateFlow<ProductRegisterState> = _uiState.asStateFlow()

    fun updateField(field: String, value: String) {
        _uiState.update { currentState ->
            when (field) {
                "nombre" -> currentState.copy(nombre = value)
                "descripcion" -> currentState.copy(descripcion = value)
                "tiempo" -> currentState.copy(tiempo = value)
                "precio" -> currentState.copy(precio = value)
                else -> currentState
            }
        }
    }

    fun updateFoto(index: Int, uri: Uri?) {
        _uiState.update { currentState ->
            val nuevasFotos = currentState.fotos.toMutableList()
            nuevasFotos[index] = uri
            currentState.copy(fotos = nuevasFotos)
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(successMessage = null, errorMessage = null) }
    }

    /**
     * @param tipoProducto: "plato" o "bebida"
     * @param resolver: Función para transformar Uri a ByteArray (proveída por la UI)
     */
    fun registrarProducto(tipoProducto: String, uriToByteArray: (Uri) -> ByteArray?) {
        val state = _uiState.value
        val validacion = ProductValidator.validate(
            state.nombre,
            state.descripcion,
            state.tiempo,
            state.precio,
            state.fotos
        )

        _uiState.update { it.copy(validationResult = validacion, errorMessage = null) }

        if (!validacion.isValid) return

        _uiState.update { it.copy(isLoading = true) }

        viewModelScope.launch {
            try {
                // 1. Validar unicidad en DB
                if (tipoProducto == "plato" && ProductRepository.existePlatoPorNombre(state.nombre.trim())) {
                    throw Exception("Ya existe un plato con ese nombre.")
                }
                if (tipoProducto == "bebida" && ProductRepository.existeBebidaPorNombre(state.nombre.trim())) {
                    throw Exception("Ya existe una bebida con ese nombre.")
                }

                // 2. Subir imágenes
                val bucket = SupabaseClient.client.storage.from("productos_fotos")
                val urls = mutableListOf<String>()

                for (uri in state.fotos) {
                    if (uri != null) {
                        val bytes = uriToByteArray(uri) ?: throw Exception("Error al procesar la imagen.")
                        val filename = "${UUID.randomUUID()}.jpg"
                        try {
                            bucket.upload(filename, bytes) {
                                upsert = true
                            }
                            val publicUrl = bucket.publicUrl(filename)
                            urls.add(publicUrl)
                        } catch (e: Exception) {
                            android.util.Log.e("ProductRegister", "Aviso en Supabase Storage: ${e.message}", e)
                            // Si Storage falla por RLS, salvaguardamos la foto real del usuario en Data URI
                            // para que NUNCA se pierda su foto real ni crashee por RLS.
                            val base64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                            urls.add("data:image/jpeg;base64,$base64")
                        }
                    } else {
                        urls.add("")
                    }
                }

                // 3. Insertar en DB
                if (tipoProducto == "plato") {
                    ProductRepository.insertarPlato(
                        Plato(
                            nombre = state.nombre.trim(),
                            descripcion = state.descripcion.trim(),
                            tiempoElaboracionMin = state.tiempo.trim().toInt(),
                            precio = state.precio.trim().toDouble(),
                            foto1Url = urls[0],
                            foto2Url = urls[1],
                            foto3Url = urls[2]
                        )
                    )
                } else {
                    ProductRepository.insertarBebida(
                        Bebida(
                            nombre = state.nombre.trim(),
                            descripcion = state.descripcion.trim(),
                            tiempoElaboracionMin = state.tiempo.trim().toInt(),
                            precio = state.precio.trim().toDouble(),
                            foto1Url = urls[0],
                            foto2Url = urls[1],
                            foto3Url = urls[2]
                        )
                    )
                }

                _uiState.update { 
                    ProductRegisterState(successMessage = "¡${tipoProducto.replaceFirstChar { it.uppercase() }} registrado correctamente!") 
                }

            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message ?: "Error desconocido") }
            }
        }
    }
}

package com.example.tfi.features.waitlist

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tfi.core.data.SessionManager
import com.example.tfi.core.data.SupabaseClient
import com.example.tfi.core.data.model.EstadoMesa
import com.example.tfi.core.data.model.ListaEspera
import com.example.tfi.core.data.model.Mesa
import com.example.tfi.core.data.repository.MesaRepository
import com.example.tfi.core.data.repository.WaitlistRepository
import com.example.tfi.shared.services.NotificationService
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class WaitlistUiState {
    object Idle : WaitlistUiState()
    object Loading : WaitlistUiState()
    object Success : WaitlistUiState()
    data class Error(val mensaje: String) : WaitlistUiState()
}

/**
 * Gestiona el flujo de la lista de espera (Puntos 9 y 10):
 * - Ingreso de comensales (anónimos o registrados)
 * - Visualización y asignación de mesas por parte del Mètre
 * - Confirmación de la mesa mediante escaneo del QR en la mesa física
 */
class WaitlistViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<WaitlistUiState>(WaitlistUiState.Idle)
    val uiState: StateFlow<WaitlistUiState> = _uiState.asStateFlow()

    private val _lista = MutableStateFlow<List<ListaEspera>>(emptyList())
    val lista: StateFlow<List<ListaEspera>> = _lista.asStateFlow()

    private val _miEntrada = MutableStateFlow<ListaEspera?>(null)
    val miEntrada: StateFlow<ListaEspera?> = _miEntrada.asStateFlow()

    /** Sube la foto del cliente anónimo a Supabase Storage y devuelve la URL pública. */
    suspend fun subirFotoAnonimoAStorage(fotoBytes: ByteArray): String? = withContext(Dispatchers.IO) {
        try {
            val filename = "anonimo_${java.util.UUID.randomUUID()}.jpg"
            val bucket = SupabaseClient.client.storage.from("productos_fotos")
            bucket.upload(filename, fotoBytes) {
                upsert = true
            }
            "https://yribuxzgggvnfaeghesv.supabase.co/storage/v1/object/public/productos_fotos/$filename"
        } catch (e: Exception) {
            Log.e("WaitlistViewModel", "Error al subir foto a Supabase Storage: ${e.message}")
            null
        }
    }

    private fun optimizarFotoBytes(bytes: ByteArray): ByteArray {
        return try {
            val original = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return bytes
            val maxDim = 480
            val scale = if (original.width > maxDim || original.height > maxDim) {
                val ratio = original.width.toFloat() / original.height.toFloat()
                if (ratio > 1) {
                    android.graphics.Bitmap.createScaledBitmap(original, maxDim, (maxDim / ratio).toInt(), true)
                } else {
                    android.graphics.Bitmap.createScaledBitmap(original, (maxDim * ratio).toInt(), maxDim, true)
                }
            } else original

            val stream = java.io.ByteArrayOutputStream()
            scale.compress(android.graphics.Bitmap.CompressFormat.JPEG, 75, stream)
            stream.toByteArray()
        } catch (_: Exception) {
            bytes
        }
    }

    /** Punto 9: Un cliente (anónimo o registrado) se anota en la lista de espera. */
    fun anunciarse(
        context: Context,
        nombre: String,
        esAnonimo: Boolean,
        perfilId: String? = null,
        fotoUrl: String? = null,
        fotoBytes: ByteArray? = null
    ) {
        _uiState.value = WaitlistUiState.Loading
        viewModelScope.launch {
            try {
                var urlFinal = fotoUrl
                if (urlFinal.isNullOrBlank() && fotoBytes != null && fotoBytes.isNotEmpty()) {
                    val optBytes = optimizarFotoBytes(fotoBytes)
                    urlFinal = subirFotoAnonimoAStorage(optBytes)
                    // Fallback seguro: Si falla storage, persistir Data URI Base64 para que siempre tenga foto
                    if (urlFinal.isNullOrBlank()) {
                        val base64 = android.util.Base64.encodeToString(optBytes, android.util.Base64.NO_WRAP)
                        urlFinal = "data:image/jpeg;base64,$base64"
                    }
                }

                val nueva = ListaEspera(
                    id = java.util.UUID.randomUUID().toString(),
                    nombre = nombre.trim(),
                    fotoUrl = urlFinal,
                    esAnonimo = esAnonimo,
                    perfilId = perfilId,
                    estado = "esperando"
                )
                val creada = WaitlistRepository.insertar(nueva)
                _miEntrada.value = creada
                // El aviso al Mètre lo gestiona AppNotificationService en el receptor
                _uiState.value = WaitlistUiState.Success
            } catch (e: Exception) {
                _uiState.value = WaitlistUiState.Error("No se pudo unir a la lista de espera: ${e.message}")
            }
        }
    }

    private var jobObservacion: Job? = null

    /** Punto 10: Inicia observación periódica de la lista de espera para sincronización multi-dispositivo. */
    fun iniciarObservacionListaEspera() {
        jobObservacion?.cancel()
        jobObservacion = viewModelScope.launch {
            while (isActive) {
                try {
                    _lista.value = WaitlistRepository.getEsperando()
                } catch (e: Exception) {
                    // Silenciar errores temporales de conexión en background polling
                }
                delay(2500)
            }
        }
    }

    fun detenerObservacion() {
        jobObservacion?.cancel()
        jobObservacion = null
    }

    /** Punto 10 (Mètre): Carga las personas esperando mesa. */
    fun cargarListaEspera() {
        viewModelScope.launch {
            try {
                _lista.value = WaitlistRepository.getEsperando()
            } catch (e: Exception) {
                _uiState.value = WaitlistUiState.Error("Error al cargar la lista: ${e.message}")
            }
        }
    }

    /** Saca a un cliente de la lista. */
    fun eliminarDeLista(id: String) {
        viewModelScope.launch {
            try {
                WaitlistRepository.eliminar(id)
                cargarListaEspera()
            } catch (e: Exception) {
                _uiState.value = WaitlistUiState.Error("Error al eliminar de la lista: ${e.message}")
            }
        }
    }

    /**
     * Punto 10 (Mètre): Asigna una mesa libre al cliente.
     * La mesa pasa temporalmente a RESERVADA hasta que el cliente escanee su QR.
     */
    fun asignarMesa(context: Context, entradaId: String, mesa: Mesa) {
        if (!mesa.estaLibre) {
            _uiState.value = WaitlistUiState.Error("La mesa N° ${mesa.numero} no está libre.")
            return
        }
        _uiState.value = WaitlistUiState.Loading
        viewModelScope.launch {
            try {
                // Doble chequeo: verificar que la mesa no tenga ya una asignación activa a otro comensal
                val comensalActual = WaitlistRepository.getClientePorMesa(mesa.id)
                if (comensalActual != null && comensalActual.id != entradaId) {
                    _uiState.value = WaitlistUiState.Error("La mesa N° ${mesa.numero} ya está asignada a ${comensalActual.nombre}. No se le puede asignar a otro cliente.")
                    return@launch
                }

                WaitlistRepository.asignarMesa(entradaId, mesa.id)
                MesaRepository.actualizarDisponibilidad(mesa.id, EstadoMesa.OCUPADA.value)
                // El aviso al cliente lo gestiona AppNotificationService en su dispositivo
                cargarListaEspera()
                _uiState.value = WaitlistUiState.Success
            } catch (e: Exception) {
                _uiState.value = WaitlistUiState.Error("Error al asignar la mesa: ${e.message}")
            }
        }
    }

    /**
     * Punto 10 (Cliente): Valida que el QR escaneado corresponda a la mesa asignada.
     */
    fun confirmarMesaEscaneada(
        context: Context,
        entradaId: String,
        mesaEscaneada: Mesa,
        onConfirmada: () -> Unit,
        onNoCoincide: (numeroCorrecto: Int?) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val entrada = WaitlistRepository.getPorId(entradaId)
                if (entrada?.mesaId != mesaEscaneada.id) {
                    val mesaCorrecta = entrada?.mesaId?.let { MesaRepository.getPorId(it) }
                    onNoCoincide(mesaCorrecta?.numero)
                    return@launch
                }
                WaitlistRepository.marcarAtendida(entradaId)
                MesaRepository.actualizarDisponibilidad(mesaEscaneada.id, EstadoMesa.OCUPADA.value)
                SessionManager.guardarMesaAsignada(mesaEscaneada.id, mesaEscaneada.numero)
                onConfirmada()
            } catch (e: Exception) {
                _uiState.value = WaitlistUiState.Error("Error al confirmar la mesa: ${e.message}")
            }
        }
    }

    fun resetearEstado() {
        _uiState.value = WaitlistUiState.Idle
    }
}

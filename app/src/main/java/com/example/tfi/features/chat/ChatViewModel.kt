package com.example.tfi.features.chat

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tfi.core.data.model.MensajeChat
import com.example.tfi.core.data.repository.ChatRepository
import com.example.tfi.shared.services.NotificationService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ChatViewModel : ViewModel() {

    private val _mensajes = MutableStateFlow<List<MensajeChat>>(emptyList())
    val mensajes: StateFlow<List<MensajeChat>> = _mensajes.asStateFlow()

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    private var jobChat: Job? = null

    /** Observación continua del chat de una mesa para interacción simultánea multi-dispositivo */
    fun iniciarObservacionChat(mesaId: String) {
        jobChat?.cancel()
        jobChat = viewModelScope.launch {
            while (isActive) {
                try {
                    _mensajes.value = ChatRepository.getMensajesPorMesa(mesaId)
                } catch (e: Exception) {
                    // Silenciar fallos de red transitorios
                }
                delay(1800)
            }
        }
    }

    fun detenerObservacionChat() {
        jobChat?.cancel()
        jobChat = null
    }

    fun cargarMensajes(mesaId: String) {
        viewModelScope.launch {
            try {
                _mensajes.value = ChatRepository.getMensajesPorMesa(mesaId)
            } catch (e: Exception) {
                // fallback
            }
        }
    }

    fun enviarMensaje(
        context: Context,
        mesaId: String,
        remitenteId: String,
        remitenteNombre: String,
        remitenteRol: String,
        texto: String
    ) {
        if (texto.isBlank()) return
        viewModelScope.launch {
            try {
                val isoTimestamp = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                }.format(java.util.Date())

                val nuevo = MensajeChat(
                    id = java.util.UUID.randomUUID().toString(),
                    mesaId = mesaId,
                    remitenteId = remitenteId,
                    remitenteNombre = remitenteNombre,
                    remitenteRol = remitenteRol,
                    mensaje = texto.trim(),
                    creadoEn = isoTimestamp
                )
                ChatRepository.enviarMensaje(nuevo)
                _mensajes.value = ChatRepository.getMensajesPorMesa(mesaId)
                NotificationService.notificarMensajeChat(context, remitenteNombre, texto.trim())
            } catch (e: Exception) {
                // error manejado
            }
        }
    }
}

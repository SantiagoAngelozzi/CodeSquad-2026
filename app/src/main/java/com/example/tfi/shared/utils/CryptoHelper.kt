package com.example.tfi.shared.utils

import android.util.Base64
import android.util.Log
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Utilidad criptográfica para hashear y cifrar los mensajes del chat en Supabase (Punto 6).
 * Almacena el texto cifrado en la base de datos (con prefijo [ENC]) y lo descifra
 * transparentemente para la interfaz de usuario de Mozos y Clientes.
 */
object CryptoHelper {

    private const val TAG = "CryptoHelper"
    private const val PREFIX = "[ENC]"
    private const val ALGORITHM = "AES/CBC/PKCS5Padding"
    private const val SECRET_SEED = "SaboresRestauranteCodeSquad2026SecureChatKey!"

    // Derivamos una clave fija AES de 256 bits a partir de la semilla del restaurante
    private val keySpec: SecretKeySpec by lazy {
        val digest = MessageDigest.getInstance("SHA-256")
        val keyBytes = digest.digest(SECRET_SEED.toByteArray(Charsets.UTF_8))
        SecretKeySpec(keyBytes, "AES")
    }

    // Vector de inicialización estático para consistencia en mensajería
    private val ivSpec: IvParameterSpec by lazy {
        val ivBytes = "1234567890123456".toByteArray(Charsets.UTF_8)
        IvParameterSpec(ivBytes)
    }

    /**
     * Cifra un mensaje de texto plano para almacenarlo en Supabase.
     */
    fun encriptar(texto: String): String {
        if (texto.isBlank()) return texto
        if (texto.startsWith(PREFIX)) return texto // Ya está cifrado

        return try {
            val cipher = Cipher.getInstance(ALGORITHM)
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, ivSpec)
            val encryptedBytes = cipher.doFinal(texto.toByteArray(Charsets.UTF_8))
            val base64 = Base64.encodeToString(encryptedBytes, Base64.NO_WRAP)
            "$PREFIX$base64"
        } catch (e: Exception) {
            Log.e(TAG, "Error cifrando mensaje: ${e.message}")
            texto
        }
    }

    /**
     * Descifra un mensaje proveniente de Supabase. Si es texto plano legacy, lo entrega intacto.
     */
    fun desencriptar(textoCifrado: String?): String {
        if (textoCifrado.isNullOrBlank()) return ""
        if (!textoCifrado.startsWith(PREFIX)) return textoCifrado // Mensaje sin cifrar legacy

        return try {
            val base64 = textoCifrado.removePrefix(PREFIX)
            val encryptedBytes = Base64.decode(base64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(ALGORITHM)
            cipher.init(Cipher.DECRYPT_MODE, keySpec, ivSpec)
            val decryptedBytes = cipher.doFinal(encryptedBytes)
            String(decryptedBytes, Charsets.UTF_8)
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo descifrar mensaje, retornando original: ${e.message}")
            textoCifrado.removePrefix(PREFIX)
        }
    }
}

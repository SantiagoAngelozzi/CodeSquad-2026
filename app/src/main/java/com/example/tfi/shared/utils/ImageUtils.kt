package com.example.tfi.shared.utils

import android.graphics.BitmapFactory
import android.util.Base64

/**
 * Normaliza y sanea las URLs de fotos para asegurar que siempre se visualicen correctamente en Coil:
 * - Si es una foto real subida por el usuario (en Supabase Storage, URL externa válida o Base64 Data URI),
 *   la respeta y la entrega intacta.
 * - Si la URL es nula, vacía, o un placeholder antiguo ("placehold.co", "via.placeholder.com"), provee fotos
 *   gastronómicas reales en alta definición según el tipo de plato o bebida en lugar de carteles con texto del nombre.
 */
fun sanitizarUrlFoto(url: String?, nombreProducto: String = "Producto"): String {
    val limpia = url?.trim().orEmpty()

    val esDataUri = limpia.startsWith("data:image", ignoreCase = true)
    val esPlaceholder = limpia.isBlank() ||
            limpia.contains("placehold.co", ignoreCase = true) ||
            limpia.contains("via.placeholder.com", ignoreCase = true) ||
            limpia.contains("placeholder", ignoreCase = true)

    // 1. Si es foto real subida (Storage, Data URI o URL externa), conservarla tal cual
    if (esDataUri || !esPlaceholder) {
        return limpia
    }

    // 2. Si era un placeholder o nula, devolver foto gastronómica real de alta calidad
    val nombre = nombreProducto.lowercase()
    return when {
        // Platos
        nombre.contains("hamburg") -> "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=800&auto=format&fit=crop&q=80"
        nombre.contains("pizza") -> "https://images.unsplash.com/photo-1513104890138-7c749659a591?w=800&auto=format&fit=crop&q=80"
        nombre.contains("mila") || nombre.contains("napolitana") -> "https://images.unsplash.com/photo-1599974579688-8dbdd335c77f?w=800&auto=format&fit=crop&q=80"
        nombre.contains("empanada") -> "https://images.unsplash.com/photo-1628840042765-356cda07504e?w=800&auto=format&fit=crop&q=80"
        nombre.contains("ensalada") || nombre.contains("cesar") -> "https://images.unsplash.com/photo-1512621776951-a57141f2eefd?w=800&auto=format&fit=crop&q=80"
        nombre.contains("pasta") || nombre.contains("fideo") || nombre.contains("raviol") || nombre.contains("lasa") || nombre.contains("pesto") -> "https://images.unsplash.com/photo-1551183053-bf91a1d81141?w=800&auto=format&fit=crop&q=80"
        nombre.contains("bife") || nombre.contains("carne") || nombre.contains("asado") -> "https://images.unsplash.com/photo-1558030006-450675393462?w=800&auto=format&fit=crop&q=80"

        // Bebidas
        nombre.contains("cerveza") || nombre.contains("ipa") || nombre.contains("birra") -> "https://images.unsplash.com/photo-1608270119330-2228e9323ea5?w=800&auto=format&fit=crop&q=80"
        nombre.contains("vino") || nombre.contains("malbec") || nombre.contains("tinto") -> "https://images.unsplash.com/photo-1510812431401-41d2bd2722f3?w=800&auto=format&fit=crop&q=80"
        nombre.contains("agua") -> "https://images.unsplash.com/photo-1548839140-29a749e1bc4e?w=800&auto=format&fit=crop&q=80"
        nombre.contains("limonada") || nombre.contains("menta") -> "https://images.unsplash.com/photo-1513558161293-cdaf765ed2fd?w=800&auto=format&fit=crop&q=80"
        nombre.contains("cola") || nombre.contains("coca") || nombre.contains("gaseosa") -> "https://images.unsplash.com/photo-1622483767028-3f66f32aef97?w=800&auto=format&fit=crop&q=80"
        nombre.contains("whisky") || nombre.contains("whiskey") -> "https://images.unsplash.com/photo-1527281400683-1aae777175f8?w=800&auto=format&fit=crop&q=80"
        nombre.contains("vodka") || nombre.contains("trago") || nombre.contains("cocktail") -> "https://images.unsplash.com/photo-1514362545857-3bc16c4c7d1b?w=800&auto=format&fit=crop&q=80"

        // Default gastronómico
        else -> "https://images.unsplash.com/photo-1504674900247-0877df9cc836?w=800&auto=format&fit=crop&q=80"
    }
}

/**
 * Obtiene la lista de fotos garantizando que nunca quede vacía para que el carrusel siempre renderice.
 */
fun obtenerFotosDisponibles(
    foto1: String?,
    foto2: String?,
    foto3: String?,
    nombreProducto: String
): List<String> {
    val crudas = listOfNotNull(foto1, foto2, foto3)
        .map { it.trim() }
        .filter { it.isNotBlank() }

    return if (crudas.isEmpty()) {
        listOf(sanitizarUrlFoto(null, nombreProducto))
    } else {
        crudas.map { sanitizarUrlFoto(it, nombreProducto) }
    }
}

/**
 * Convierte una URL a un modelo compatible con Coil:
 * - Si es Data URI (Base64), lo decodifica a ByteArray para que Coil lo renderice al instante sin errores de red.
 * - Si es una URL HTTP/HTTPS, la entrega limpia.
 */
fun obtenerModeloImagen(url: String): Any {
    val limpia = url.trim()
    if (limpia.startsWith("data:image", ignoreCase = true) && limpia.contains("base64,")) {
        return try {
            val base64Data = limpia.substringAfter("base64,")
            Base64.decode(base64Data, Base64.DEFAULT)
        } catch (e: Exception) {
            limpia
        }
    }
    return limpia
}

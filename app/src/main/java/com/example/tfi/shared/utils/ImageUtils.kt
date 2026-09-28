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
 * Devuelve un trío de fotos temáticas de alta definición según la categoría/nombre del producto.
 */
fun obtenerTrioFotosPorDefecto(nombreProducto: String): Triple<String, String, String> {
    val nombre = nombreProducto.lowercase()
    return when {
        // Postres y dulces
        nombre.contains("postre") || nombre.contains("torta") || nombre.contains("flan") ||
                nombre.contains("helado") || nombre.contains("brownie") || nombre.contains("dulce") ||
                nombre.contains("chocotorta") || nombre.contains("tiramisu") || nombre.contains("volcan") -> Triple(
            "https://images.unsplash.com/photo-1551024709-8f23befc6f87?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1578985545062-69928b1d9587?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1563729784474-d77dbb933a9e?w=800&auto=format&fit=crop&q=80"
        )

        // Hamburguesas
        nombre.contains("hamburg") -> Triple(
            "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1586190848861-99aa4a171e90?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1550547660-d9450f859349?w=800&auto=format&fit=crop&q=80"
        )

        // Pizzas
        nombre.contains("pizza") -> Triple(
            "https://images.unsplash.com/photo-1513104890138-7c749659a591?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1565299624946-b28f40a0ae38?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1574071318508-1cdbab80d002?w=800&auto=format&fit=crop&q=80"
        )

        // Carnes / Milanesas / Asado
        nombre.contains("mila") || nombre.contains("napolitana") || nombre.contains("carne") ||
                nombre.contains("bife") || nombre.contains("asado") -> Triple(
            "https://images.unsplash.com/photo-1599974579688-8dbdd335c77f?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1558030006-450675393462?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1544025162-d76694265947?w=800&auto=format&fit=crop&q=80"
        )

        // Empanadas
        nombre.contains("empanada") -> Triple(
            "https://images.unsplash.com/photo-1628840042765-356cda07504e?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1608897013039-887f21d8c804?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1541592106381-b31e9677c0e5?w=800&auto=format&fit=crop&q=80"
        )

        // Pastas
        nombre.contains("pasta") || nombre.contains("fideo") || nombre.contains("raviol") ||
                nombre.contains("lasa") || nombre.contains("pesto") -> Triple(
            "https://images.unsplash.com/photo-1551183053-bf91a1d81141?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1621996346565-e3d5d62810a9?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?w=800&auto=format&fit=crop&q=80"
        )

        // Ensaladas
        nombre.contains("ensalada") || nombre.contains("cesar") -> Triple(
            "https://images.unsplash.com/photo-1512621776951-a57141f2eefd?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1540420773420-3366772f4999?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1546069901-ba9599a7e63c?w=800&auto=format&fit=crop&q=80"
        )

        // Cervezas
        nombre.contains("cerveza") || nombre.contains("ipa") || nombre.contains("birra") -> Triple(
            "https://images.unsplash.com/photo-1608270119330-2228e9323ea5?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1535958636474-b021ee887b13?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1566633806327-68e152aaf26d?w=800&auto=format&fit=crop&q=80"
        )

        // Vinos
        nombre.contains("vino") || nombre.contains("malbec") || nombre.contains("tinto") -> Triple(
            "https://images.unsplash.com/photo-1510812431401-41d2bd2722f3?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1506377247377-2a5b3b417ebb?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1558001373-4b93452086ac?w=800&auto=format&fit=crop&q=80"
        )

        // Tragos y cócteles
        nombre.contains("trago") || nombre.contains("cocktail") || nombre.contains("gin") ||
                nombre.contains("fernet") || nombre.contains("vodka") || nombre.contains("whisky") -> Triple(
            "https://images.unsplash.com/photo-1514362545857-3bc16c4c7d1b?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1551024709-8f23befc6f87?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1527281400683-1aae777175f8?w=800&auto=format&fit=crop&q=80"
        )

        // Bebidas sin alcohol / jugos / aguas
        nombre.contains("agua") || nombre.contains("limonada") || nombre.contains("gaseosa") ||
                nombre.contains("cola") || nombre.contains("jugo") -> Triple(
            "https://images.unsplash.com/photo-1513558161293-cdaf765ed2fd?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1622483767028-3f66f32aef97?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1548839140-29a749e1bc4e?w=800&auto=format&fit=crop&q=80"
        )

        // General gastronómico
        else -> Triple(
            "https://images.unsplash.com/photo-1504674900247-0877df9cc836?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1555939594-58d7cb561ad1?w=800&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1498837167922-ddd27525d352?w=800&auto=format&fit=crop&q=80"
        )
    }
}

/**
 * Obtiene la lista de fotos garantizando exactamente 3 imágenes individuales por producto (Punto 11).
 * Si alguna foto de las 3 falta o está vacía, se complementa con fotos temáticas de alta calidad.
 */
fun obtenerFotosDisponibles(
    foto1: String?,
    foto2: String?,
    foto3: String?,
    nombreProducto: String
): List<String> {
    val trioDefecto = obtenerTrioFotosPorDefecto(nombreProducto)
    val f1 = if (!foto1.isNullOrBlank()) sanitizarUrlFoto(foto1, nombreProducto) else trioDefecto.first
    val f2 = if (!foto2.isNullOrBlank()) sanitizarUrlFoto(foto2, nombreProducto) else trioDefecto.second
    val f3 = if (!foto3.isNullOrBlank()) sanitizarUrlFoto(foto3, nombreProducto) else trioDefecto.third

    return listOf(f1, f2, f3)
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

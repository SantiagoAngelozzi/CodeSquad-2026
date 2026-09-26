package com.example.tfi.shared.utils

/**
 * Normaliza y sanea las URLs de fotos para asegurar que siempre se visualicen correctamente en Coil.
 * - Corrige 'via.placeholder.com' que genera errores SSL / caída de servicio reemplazándolo con placehold.co PNG.
 * - Corrige 'placehold.co' agregando extensión .png para recibir imágenes rasterizadas compatibles sin requerir decodificador vectorial.
 * - Provee fallback automático con el nombre del producto si la URL es nula o vacía.
 */
fun sanitizarUrlFoto(url: String?, nombreProducto: String = "Producto"): String {
    val nombreCodificado = nombreProducto.trim().replace(" ", "+").ifBlank { "Producto" }
    if (url.isNullOrBlank()) {
        return "https://placehold.co/600x400.png?text=$nombreCodificado"
    }
    val limpia = url.trim()
    if (limpia.contains("via.placeholder.com", ignoreCase = true)) {
        return "https://placehold.co/600x400.png?text=$nombreCodificado"
    }
    if (limpia.contains("placehold.co/600x400", ignoreCase = true) && !limpia.contains(".png", ignoreCase = true)) {
        return limpia.replace("placehold.co/600x400", "placehold.co/600x400.png")
    }
    return limpia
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

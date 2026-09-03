package com.example.tfi.shared.utils

/**
 * Decodificador del contenido del código PDF417 del DNI argentino (dorso).
 *
 * El DNI argentino (desde ~2012) codifica sus datos en un PDF417 con
 * campos separados por '@'. El orden públicamente documentado es:
 *
 *   [0] Apellido
 *   [1] Nombre
 *   [2] Sexo (M/F/X)
 *   [3] Número de DNI
 *   [4] Ejemplar (letra: A, B, C... indica duplicado/original)
 *   [5] Número de trámite
 *   [6] (variable — a veces vacío según año de emisión)
 *   [7] Fecha de nacimiento (dd/mm/aaaa)
 *   [8] Fecha de emisión (dd/mm/aaaa)
 *   [9] CUIL (11 dígitos, en documentos más nuevos)
 *
 * IMPORTANTE: el orden puede variar levemente según el año de emisión
 * del documento (versiones viejas vs. nuevas del trámite). Antes de
 * confiar en esto para el video de entrega, escaneen un DNI real,
 * loguen `rawSegments` con Log.d y verifiquen que los índices coincidan.
 * Si no coinciden, solo hay que reordenar los índices de abajo.
 */

object DniParser {

    data class DniData(
        val apellido: String,
        val nombre: String,
        val sexo: String,
        val dni: String,
        val fechaNacimiento: String,
        val cuil: String?,
        val rawSegments: List<String> // guardado para debug si algo no calza
    )

    fun parse(rawContent: String): DniData? {
        val segments = rawContent
            .split("@")
            .map { it.trim() }

        // Formato inesperado (por ejemplo, escanearon un QR que no es de DNI)
        if (segments.size < 8) return null

        return try {
            DniData(
                apellido = segments[0],
                nombre = segments[1],
                sexo = segments.getOrNull(2) ?: "",
                dni = segments[3],
                fechaNacimiento = segments.getOrNull(7) ?: "",
                cuil = segments.getOrNull(9)?.takeIf { it.length == 11 && it.all(Char::isDigit) },
                rawSegments = segments
            )
        } catch (e: Exception) {
            null
        }
    }

    /** true si el contenido escaneado tiene "forma" de DNI argentino (antes de parsear) */
    fun looksLikeDni(rawContent: String): Boolean =
        rawContent.contains("@") && rawContent.split("@").size >= 8
}
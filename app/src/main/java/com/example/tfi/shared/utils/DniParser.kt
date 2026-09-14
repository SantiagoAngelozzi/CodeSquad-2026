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
        if (segments.size < 7) return null

        return try {
            val esFormatoConTramitePrimero = (segments.getOrNull(3)?.uppercase() in listOf("M", "F", "X")) ||
                (segments[0].isNotEmpty() && segments[0].all(Char::isDigit) && segments[0].length >= 8)

            val apellido: String
            val nombre: String
            val sexo: String
            val dni: String
            val fechaNac: String

            if (esFormatoConTramitePrimero && segments.size >= 5) {
                apellido = segments[1]
                nombre = segments[2]
                sexo = segments.getOrNull(3)?.uppercase() ?: ""
                dni = segments[4].filter(Char::isDigit)
                fechaNac = segments.getOrNull(6) ?: segments.getOrNull(7) ?: ""
            } else {
                apellido = segments[0]
                nombre = segments[1]
                sexo = segments.getOrNull(2)?.uppercase() ?: ""
                dni = segments.getOrNull(3)?.filter(Char::isDigit) ?: ""
                fechaNac = segments.getOrNull(6) ?: segments.getOrNull(7) ?: ""
            }

            // Buscar CUIL explícito si viene en los segmentos (11 dígitos continuos)
            val cuil = segments.firstOrNull { it.length == 11 && it.all(Char::isDigit) && it != segments[0] }
                ?: segments.getOrNull(9)?.takeIf { it.length == 11 && it.all(Char::isDigit) }

            DniData(
                apellido = apellido,
                nombre = nombre,
                sexo = sexo,
                dni = dni,
                fechaNacimiento = fechaNac,
                cuil = cuil,
                rawSegments = segments
            )
        } catch (e: Exception) {
            null
        }
    }

    /** true si el contenido escaneado tiene "forma" de DNI argentino (antes de parsear) */
    fun looksLikeDni(rawContent: String): Boolean =
        rawContent.contains("@") && rawContent.split("@").size >= 6
}
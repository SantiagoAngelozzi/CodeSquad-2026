package com.example.tfi.features.games.model

enum class EstadoLetra {
    CORRECTA,   // verde
    PRESENTE,   // amarillo
    AUSENTE     // gris
}

data class LetraEvaluada(val letra: Char, val estado: EstadoLetra)

// evalua un intento contra la palabra objetivo, letra por letra.
// dos pasadas para manejar letras repetidas: primero se marcan las correctas
// y se "consumen" del pool de la palabra, recien despues se chequean las
// presentes contra lo que quedo sin consumir.

object WordleEvaluator {

    fun evaluarIntento(intento: String, objetivo: String): List<LetraEvaluada> {
        val intentoN = normalizar(intento)
        val objetivoN = normalizar(objetivo)
        require(intentoN.length == objetivoN.length)

        val resultado = MutableList(intentoN.length) { LetraEvaluada(intentoN[it], EstadoLetra.AUSENTE) }
        val disponibles = objetivoN.toMutableList()

        for (i in intentoN.indices) {
            if (intentoN[i] == objetivoN[i]) {
                resultado[i] = LetraEvaluada(intentoN[i], EstadoLetra.CORRECTA)
                disponibles[i] = ' '
            }
        }

        for (i in intentoN.indices) {
            if (resultado[i].estado == EstadoLetra.CORRECTA) continue
            val idx = disponibles.indexOf(intentoN[i])
            if (idx != -1) {
                resultado[i] = LetraEvaluada(intentoN[i], EstadoLetra.PRESENTE)
                disponibles[idx] = ' '
            }
        }

        return resultado
    }
    fun huboAlgunAcierto(evaluacion: List<LetraEvaluada>): Boolean =
        evaluacion.any { it.estado == EstadoLetra.CORRECTA }

    fun esVictoria(evaluacion: List<LetraEvaluada>): Boolean =
        evaluacion.all { it.estado == EstadoLetra.CORRECTA }

    private fun normalizar(texto: String): String =
        texto.uppercase()
            .replace("Á", "A").replace("É", "E").replace("Í", "I")
            .replace("Ó", "O").replace("Ú", "U")
}
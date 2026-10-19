package com.example.tfi.features.games.model

data class DescuentoJuego(
    val juego: String,
    val porcentaje: Int
)

object GameConfig {
    const val JUEGO_WORDLE = "Wordle"
    const val JUEGO_MEMORIA = "Memoria"
    const val JUEGO_TRIVIA = "Trivia"
    const val descuentoWordle = 10
    const val descuentoMemoria = 15
    const val descuentoTrivia = 20
    const val intentosMaximosWordle = 5
    const val longitudMaximaWordle = 7
    const val columnasMemoria = 3
    const val erroresMaximosMemoria = 8
    const val preguntasTrivia = 5
}

package com.example.tfi.features.games.model

data class DescuentoJuego(
    val juego: String,
    val porcentaje: Int
)

object GameConfig {
    const val JUEGO_WORDLE = "Wordle"
    const val descuentoWordle = 10
    const val intentosMaximosWordle = 5
}

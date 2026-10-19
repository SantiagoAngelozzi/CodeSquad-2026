package com.example.tfi.features.games.model

data class CartaMemoria(
    val id: Int,
    val par: Int,
    val emoji: String,
    val nombre: String
)

object CartasMemoria {
    private val platos = listOf(
        "🍕" to "Pizza",
        "🍔" to "Hamburguesa",
        "🌮" to "Taco",
        "🍣" to "Sushi",
        "🍩" to "Dona",
        "🥗" to "Ensalada"
    )

    val cantidadPares: Int get() = platos.size

    fun generarMazo(): List<CartaMemoria> {
        val cartas = platos.flatMapIndexed { indice, (emoji, nombre) ->
            listOf(
                CartaMemoria(id = indice * 2, par = indice, emoji = emoji, nombre = nombre),
                CartaMemoria(id = indice * 2 + 1, par = indice, emoji = emoji, nombre = nombre)
            )
        }
        return cartas.shuffled()
    }
}

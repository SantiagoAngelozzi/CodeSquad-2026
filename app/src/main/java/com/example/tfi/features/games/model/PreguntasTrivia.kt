package com.example.tfi.features.games.model

data class PreguntaTrivia(
    val enunciado: String,
    val opciones: List<String>,
    val correcta: Int
)

object PreguntasTrivia {
    private val banco = listOf(
        PreguntaTrivia("¿De qué país es originario el sushi?", listOf("China", "Japón", "Tailandia", "Corea"), 1),
        PreguntaTrivia("¿Cuál es el ingrediente principal del guacamole?", listOf("Pepino", "Zapallo", "Palta", "Espinaca"), 2),
        PreguntaTrivia("¿Qué hierba es la base de la salsa pesto?", listOf("Perejil", "Albahaca", "Orégano", "Romero"), 1),
        PreguntaTrivia("¿Qué cereal es la base de la polenta?", listOf("Trigo", "Arroz", "Avena", "Maíz"), 3),
        PreguntaTrivia("¿Qué lleva por encima una milanesa a la napolitana?", listOf("Jamón, salsa de tomate y queso", "Huevo frito", "Palta y limón", "Panceta y cebolla"), 0),
        PreguntaTrivia("¿Qué pasta tiene forma de moño o mariposa?", listOf("Tallarín", "Penne", "Farfalle", "Ravioles"), 2),
        PreguntaTrivia("¿Cuál es el ingrediente principal del chimichurri?", listOf("Perejil", "Menta", "Cilantro", "Eneldo"), 0),
        PreguntaTrivia("¿Qué café italiano se prepara con leche espumada?", listOf("Ristretto", "Cappuccino", "Americano", "Lungo"), 1),
        PreguntaTrivia("¿Con qué ingredientes se elabora el dulce de leche?", listOf("Leche y azúcar", "Crema y miel", "Manteca y harina", "Leche y cacao"), 0),
        PreguntaTrivia("¿De qué país proviene el risotto?", listOf("Francia", "España", "Grecia", "Italia"), 3)
    )

    fun seleccionar(cantidad: Int): List<PreguntaTrivia> =
        banco.shuffled().take(cantidad).map { pregunta ->
            val opcionesMezcladas = pregunta.opciones.withIndex().shuffled()
            PreguntaTrivia(
                enunciado = pregunta.enunciado,
                opciones = opcionesMezcladas.map { it.value },
                correcta = opcionesMezcladas.indexOfFirst { it.index == pregunta.correcta }
            )
        }
}

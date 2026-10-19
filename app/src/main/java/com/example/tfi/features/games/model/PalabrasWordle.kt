package com.example.tfi.features.games.model

data class PalabraWordle(
    val palabra: String,
    val datoCurioso: String
)
/*TODO: descripciones y palabras a modificar */
object PalabrasWordle {
    val banco = listOf(
        /*PalabraWordle("MATE", "¿Sabías que el mate es una infusión de origen guaraní compartida en varios países de Sudamérica?"), */
        PalabraWordle("FLAN", "¿Sabías que el flan tiene raíces romanas y llegó a Latinoamérica con la colonización española?"),
        PalabraWordle("ASADO", "¿Sabías que el asado argentino tradicionalmente se cocina a fuego lento, no a las brasas directas?"),
        PalabraWordle("PIZZA", "¿Sabías que la pizza llegó a Argentina de la mano de inmigrantes italianos a fines del siglo XIX?"),
        PalabraWordle("LOCRO", "¿Sabías que el locro es un plato típico del 25 de mayo en Argentina, hecho con maíz y zapallo?"),
        PalabraWordle("BUDIN", "¿Sabías que el budín de pan es una forma de aprovechar el pan que sobra, para no desperdiciarlo?"),
        PalabraWordle("FIDEOS", "¿Sabías que los fideos llegaron a Sudamérica gracias a la inmigración italiana?"),
        PalabraWordle("HELADO", "¿Sabías que el helado artesanal argentino tiene fuerte influencia de las heladerías italianas?"),
        PalabraWordle("POSTRE", "¿Sabías que la palabra 'postre' viene del latín 'posterus', que significa 'lo que viene después'?"),
        /*PalabraWordle("ALFAJOR", "¿Sabías que el alfajor tiene origen árabe y llegó a América a través de España?"), */
        PalabraWordle("CHORIPAN", "¿Sabías que el choripán es uno de los platos callejeros más elegidos en los asados argentinos?"),
        PalabraWordle("MILANESA", "¿Sabías que la milanesa llegó a Argentina de la mano de inmigrantes italianos, inspirada en la cotoletta?"),
        PalabraWordle("EMPANADA", "¿Sabías que cada provincia argentina tiene su propia receta y forma de repulgue de empanada?"),
        PalabraWordle("ENSALADA", "¿Sabías que la ensalada mixta es un clásico infaltable del asado argentino?"),
        PalabraWordle("CHURRASCO", "¿Sabías que el churrasco es un corte de carne fina que se cocina rápido, a diferencia de otros cortes de asado?"),
        PalabraWordle("PAELLA", "¿Sabías que la paella nació en Valencia y su nombre viene de la sartén en la que se cocina?"),
        PalabraWordle("ARROZ", "¿Sabías que el arroz es el alimento básico de más de la mitad de la población mundial?"),
        PalabraWordle("CAZUELA", "¿Sabías que la cazuela es el recipiente de barro o hierro que da nombre a los guisos que se sirven en él mismo?"),
        PalabraWordle("QUESO", "¿Sabías que existen más de mil variedades de queso en el mundo?")
    )

    fun palabraAleatoria(): PalabraWordle =
        banco.filter { it.palabra.length <= GameConfig.longitudMaximaWordle }.random()
}
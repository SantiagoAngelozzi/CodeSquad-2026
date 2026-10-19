package com.example.tfi.features.survey.model

import com.example.tfi.core.data.model.Encuesta
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class PuntoSemanal(
    val etiqueta: String,
    val promedio: Float?,
    val cantidad: Int
)

data class ResumenEncuestas(
    val total: Int,
    val distribucionSatisfaccion: Map<Int, Int>,
    val promedioSatisfaccion: Float,
    val promedioComida: Float,
    val promedioAtencion: Float,
    val porcentajeVolveria: Int,
    val porcentajePositivo: Int,
    val aspectos: List<Pair<String, Int>>,
    val evolucionSemanal: List<PuntoSemanal>
) {
    companion object {
        const val MILIS_SEMANA = 7L * 24 * 60 * 60 * 1000
        const val SEMANAS_ANALIZADAS = 4

        val ASPECTOS_DISPONIBLES = listOf("Comida", "Atención", "Ambiente", "Precio", "Limpieza")

        fun etiquetaSatisfaccion(valor: Int): String = when (valor) {
            5 -> "Excelente"
            4 -> "Muy bueno"
            3 -> "Bueno"
            2 -> "Regular"
            else -> "Malo"
        }

        fun parsearEpoch(fecha: String?): Long? {
            if (fecha.isNullOrBlank() || fecha.length < 19) return null
            return try {
                val formato = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                formato.parse(fecha.replace(" ", "T").take(19))?.time
            } catch (_: Exception) {
                null
            }
        }

        fun calcular(encuestas: List<Encuesta>, ahoraMillis: Long = System.currentTimeMillis()): ResumenEncuestas {
            val total = encuestas.size
            val distribucion = (1..5).associateWith { nivel -> encuestas.count { it.satisfaccionGeneral == nivel } }
            fun promedio(valores: List<Int>) = if (valores.isEmpty()) 0f else valores.sum().toFloat() / valores.size

            val aspectos = ASPECTOS_DISPONIBLES.map { aspecto ->
                aspecto to encuestas.count { encuesta -> encuesta.aspectosDestacados.any { it.equals(aspecto, ignoreCase = true) } }
            }

            val semanas = (0 until SEMANAS_ANALIZADAS).map { indice ->
                val desdeAtras = SEMANAS_ANALIZADAS - 1 - indice
                val delGrupo = encuestas.filter { encuesta ->
                    val epoch = parsearEpoch(encuesta.creadoEn) ?: return@filter false
                    val semanasAtras = ((ahoraMillis - epoch) / MILIS_SEMANA).toInt()
                    epoch <= ahoraMillis && semanasAtras == desdeAtras
                }
                PuntoSemanal(
                    etiqueta = "Semana ${indice + 1}",
                    promedio = if (delGrupo.isEmpty()) null else promedio(delGrupo.map { it.satisfaccionGeneral }),
                    cantidad = delGrupo.size
                )
            }

            return ResumenEncuestas(
                total = total,
                distribucionSatisfaccion = distribucion,
                promedioSatisfaccion = promedio(encuestas.map { it.satisfaccionGeneral }),
                promedioComida = promedio(encuestas.map { it.calidadComida }),
                promedioAtencion = promedio(encuestas.map { it.atencionMozo }),
                porcentajeVolveria = if (total == 0) 0 else Math.round(encuestas.count { it.volveria } * 100f / total),
                porcentajePositivo = if (total == 0) 0 else Math.round(encuestas.count { it.satisfaccionGeneral >= 4 } * 100f / total),
                aspectos = aspectos,
                evolucionSemanal = semanas
            )
        }
    }
}

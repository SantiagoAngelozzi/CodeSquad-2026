package com.example.tfi.features.survey

import com.example.tfi.core.data.model.Encuesta
import com.example.tfi.features.survey.model.ResumenEncuestas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class ResumenEncuestasTest {

    private val formato = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    private fun encuesta(satisfaccion: Int, fecha: String, volveria: Boolean = true, aspectos: List<String> = emptyList()) =
        Encuesta(
            nombreCliente = "Cliente",
            satisfaccionGeneral = satisfaccion,
            calidadComida = satisfaccion,
            atencionMozo = satisfaccion,
            rapidez = "adecuado",
            volveria = volveria,
            aspectosDestacados = aspectos,
            creadoEn = fecha
        )

    @Test
    fun calcula_distribucion_promedios_y_porcentajes() {
        val ahora = formato.parse("2026-10-18T12:00:00")!!.time
        val resumen = ResumenEncuestas.calcular(
            listOf(
                encuesta(5, "2026-10-17T10:00:00", aspectos = listOf("Comida")),
                encuesta(3, "2026-10-16T10:00:00", volveria = false, aspectos = listOf("Comida", "Precio")),
                encuesta(1, "2026-10-15T10:00:00")
            ),
            ahora
        )
        assertEquals(3, resumen.total)
        assertEquals(1, resumen.distribucionSatisfaccion[5])
        assertEquals(3f, resumen.promedioSatisfaccion, 0.001f)
        assertEquals(33, resumen.porcentajePositivo)
        assertEquals(67, resumen.porcentajeVolveria)
        assertEquals(2, resumen.aspectos.first { it.first == "Comida" }.second)
    }

    @Test
    fun agrupa_la_evolucion_en_cuatro_semanas() {
        val ahora = formato.parse("2026-10-18T12:00:00")!!.time
        val resumen = ResumenEncuestas.calcular(
            listOf(
                encuesta(5, "2026-10-17T10:00:00"),
                encuesta(3, "2026-10-12T10:00:00"),
                encuesta(2, "2026-10-04T10:00:00"),
                encuesta(1, "2026-08-01T10:00:00")
            ),
            ahora
        )
        assertEquals(4, resumen.evolucionSemanal.size)
        assertEquals(4f, resumen.evolucionSemanal[3].promedio!!, 0.001f)
        assertEquals(2f, resumen.evolucionSemanal[1].promedio!!, 0.001f)
        assertNull(resumen.evolucionSemanal[0].promedio)
    }

    @Test
    fun sin_encuestas_devuelve_valores_en_cero() {
        val resumen = ResumenEncuestas.calcular(emptyList())
        assertEquals(0, resumen.total)
        assertEquals(0, resumen.porcentajeVolveria)
    }
}

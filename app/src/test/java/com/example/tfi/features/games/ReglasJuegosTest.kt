package com.example.tfi.features.games

import com.example.tfi.core.data.model.IntentoJuego
import com.example.tfi.features.games.model.AccesoJuego
import com.example.tfi.features.games.model.HabilitacionJuegos
import com.example.tfi.features.games.model.ReglasJuegos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReglasJuegosTest {

    private val habilitado = HabilitacionJuegos(tieneEstadia = true, pedidoConfirmado = true)

    private fun acceso(
        esAnonimo: Boolean = false,
        habilitacion: HabilitacionJuegos = habilitado,
        beneficio: Boolean = false,
        yaJugo: Boolean = false
    ) = ReglasJuegos.evaluarAcceso(esAnonimo, habilitacion, beneficio, yaJugo)

    @Test
    fun el_cliente_anonimo_no_puede_jugar() {
        assertTrue(acceso(esAnonimo = true) is AccesoJuego.Bloqueado)
    }

    @Test
    fun sin_pedido_confirmado_no_se_puede_jugar() {
        assertTrue(acceso(habilitacion = habilitado.copy(pedidoConfirmado = false)) is AccesoJuego.Bloqueado)
        assertTrue(acceso(habilitacion = HabilitacionJuegos()) is AccesoJuego.Bloqueado)
    }

    @Test
    fun primer_intento_de_un_juego_suma_descuento() {
        assertEquals(AccesoJuego.Permitido(libre = false), acceso())
    }

    @Test
    fun un_juego_ya_intentado_sin_premio_queda_bloqueado() {
        assertTrue(acceso(yaJugo = true) is AccesoJuego.Bloqueado)
    }

    @Test
    fun con_el_premio_obtenido_se_juega_libre_aunque_ya_haya_jugado() {
        assertEquals(AccesoJuego.Permitido(libre = true), acceso(beneficio = true, yaJugo = true))
        assertEquals(AccesoJuego.Permitido(libre = true), acceso(beneficio = true, habilitacion = habilitado.copy(cuentaPedida = true)))
    }

    @Test
    fun con_la_cuenta_pedida_ya_no_se_gana_descuento() {
        assertTrue(acceso(habilitacion = habilitado.copy(cuentaPedida = true)) is AccesoJuego.Bloqueado)
    }

    @Test
    fun el_descuento_es_el_del_primer_intento_ganado() {
        val intentos = listOf(
            IntentoJuego(listaEsperaId = "e", juego = "Trivia", gano = true, porcentaje = 20, creadoEn = "2026-10-20T10:05:00"),
            IntentoJuego(listaEsperaId = "e", juego = "Wordle", gano = false, porcentaje = 0, creadoEn = "2026-10-20T10:00:00"),
            IntentoJuego(listaEsperaId = "e", juego = "Memoria", gano = true, porcentaje = 15, creadoEn = "2026-10-20T10:02:00")
        )
        val descuento = ReglasJuegos.primerDescuento(intentos)
        assertEquals("Memoria", descuento?.juego)
        assertEquals(15, descuento?.porcentaje)
    }

    @Test
    fun sin_intentos_ganados_no_hay_descuento() {
        assertNull(ReglasJuegos.primerDescuento(listOf(IntentoJuego(listaEsperaId = "e", juego = "Wordle"))))
    }
}

package com.example.tfi.features.billing

import com.example.tfi.core.data.model.NivelPropina
import com.example.tfi.core.data.model.calcularMontosCuenta
import com.example.tfi.shared.utils.FormatoMoneda
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CuentaTest {

    @Test
    fun calcula_descuento_y_propina_sobre_el_monto_con_descuento() {
        val montos = calcularMontosCuenta(subtotal = 10000.0, descuentoPorcentaje = 15, propinaPorcentaje = 10)
        assertEquals(1500.0, montos.descuentoMonto, 0.001)
        assertEquals(8500.0, montos.base, 0.001)
        assertEquals(850.0, montos.propinaMonto, 0.001)
        assertEquals(9350.0, montos.total, 0.001)
    }

    @Test
    fun sin_descuento_ni_propina_el_total_es_el_subtotal() {
        val montos = calcularMontosCuenta(subtotal = 4321.5, descuentoPorcentaje = 0, propinaPorcentaje = null)
        assertEquals(4321.5, montos.total, 0.001)
    }

    @Test
    fun interpreta_los_cinco_qr_de_propina() {
        assertEquals(NivelPropina.EXCELENTE, NivelPropina.desdeQr("PROPINA:20"))
        assertEquals(NivelPropina.MUY_BUENO, NivelPropina.desdeQr("PROPINA:15"))
        assertEquals(NivelPropina.BUENO, NivelPropina.desdeQr("propina:10"))
        assertEquals(NivelPropina.REGULAR, NivelPropina.desdeQr("PROPINA:5"))
        assertEquals(NivelPropina.MALO, NivelPropina.desdeQr("PROPINA:0"))
    }

    @Test
    fun rechaza_qr_que_no_son_de_propina() {
        assertNull(NivelPropina.desdeQr("MESA:3"))
        assertNull(NivelPropina.desdeQr("PROPINA:30"))
        assertNull(NivelPropina.desdeQr("INGRESO_LOCAL"))
    }

    @Test
    fun formatea_montos_en_pesos_argentinos() {
        assertEquals("$ 12.345,50", FormatoMoneda.formatear(12345.5))
        assertEquals("$ 0,00", FormatoMoneda.formatear(0.0))
    }
}

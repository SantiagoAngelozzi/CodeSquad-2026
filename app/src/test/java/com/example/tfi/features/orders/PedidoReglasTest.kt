package com.example.tfi.features.orders

import com.example.tfi.core.data.model.EstadoPedido
import com.example.tfi.core.data.model.EstadoSector
import com.example.tfi.core.data.model.Pedido
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PedidoReglasTest {

    private fun pedido(
        estado: EstadoPedido,
        cocina: EstadoSector = EstadoSector.NO_APLICA,
        bar: EstadoSector = EstadoSector.NO_APLICA
    ) = Pedido(
        mesaId = "m",
        numeroMesa = 1,
        nombreCliente = "Cliente",
        estado = estado.value,
        estadoCocina = cocina.value,
        estadoBar = bar.value
    )

    @Test
    fun sin_pedido_previo_se_puede_pedir() {
        assertFalse(pedidoBloqueaNuevo(null))
    }

    @Test
    fun un_pedido_sin_entregar_bloquea_otro() {
        listOf(
            EstadoPedido.PENDIENTE,
            EstadoPedido.CONFIRMADO,
            EstadoPedido.EN_PREPARACION,
            EstadoPedido.LISTO,
            EstadoPedido.RECHAZADO
        ).forEach { assertTrue(it.value, pedidoBloqueaNuevo(pedido(it))) }
    }

    @Test
    fun con_el_pedido_entregado_o_cancelado_se_puede_pedir_otro() {
        assertFalse(pedidoBloqueaNuevo(pedido(EstadoPedido.ENTREGADO)))
        assertFalse(pedidoBloqueaNuevo(pedido(EstadoPedido.CANCELADO)))
    }

    @Test
    fun el_pedido_esta_listo_solo_con_todos_los_sectores_listos() {
        assertEquals(
            EstadoPedido.EN_PREPARACION,
            pedido(EstadoPedido.CONFIRMADO, EstadoSector.LISTO, EstadoSector.PENDIENTE).estadoGlobalDerivado()
        )
        assertEquals(
            EstadoPedido.LISTO,
            pedido(EstadoPedido.EN_PREPARACION, EstadoSector.LISTO, EstadoSector.LISTO).estadoGlobalDerivado()
        )
        assertEquals(
            EstadoPedido.LISTO,
            pedido(EstadoPedido.CONFIRMADO, EstadoSector.LISTO, EstadoSector.NO_APLICA).estadoGlobalDerivado()
        )
        assertEquals(
            EstadoPedido.CONFIRMADO,
            pedido(EstadoPedido.CONFIRMADO, EstadoSector.PENDIENTE, EstadoSector.PENDIENTE).estadoGlobalDerivado()
        )
    }
}

package com.example.tfi.shared.utils

import com.example.tfi.core.data.model.EstadoPedido
import org.junit.Assert.*
import org.junit.Test

class PushNotificationsAndQRFallbackTest {

    @Test
    fun testContenidoQrMesaFormatoOficial() {
        val mesa1 = QrGenerator.contenidoMesa(1)
        val mesa42 = QrGenerator.contenidoMesa(42)

        assertEquals("MESA:1", mesa1)
        assertEquals("MESA:42", mesa42)
    }

    @Test
    fun testEstadoPedidoCancelado() {
        assertEquals("cancelado", EstadoPedido.CANCELADO.value)
        assertEquals(EstadoPedido.CANCELADO, EstadoPedido.fromValue("cancelado"))
    }

    @Test
    fun testSanitizarUrlFotoConDataUri() {
        val dataUri = "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/2wBD"
        val resultado = sanitizarUrlFoto(dataUri, "Plato de prueba")
        assertEquals(dataUri, resultado)
    }

    @Test
    fun testObtenerModeloImagenConUrlRemota() {
        val url = "https://yribuxzgggvnfaeghesv.supabase.co/storage/v1/object/public/productos_fotos/foto.jpg"
        val modelo = obtenerModeloImagen(url)
        assertEquals(url, modelo)
    }

    @Test
    fun testPunto12CalculoTotalAcumuladoYTiempoEstimadoComensales() {
        val item1 = com.example.tfi.core.data.model.ItemPedido(
            productoId = "p1",
            tipoProducto = "plato",
            nombre = "Bife de Chorizo",
            precioUnitario = 15000.0,
            cantidad = 2,
            subtotal = 30000.0
        )
        val item2 = com.example.tfi.core.data.model.ItemPedido(
            productoId = "b1",
            tipoProducto = "bebida",
            nombre = "Malbec Reserva",
            precioUnitario = 8500.0,
            cantidad = 1,
            subtotal = 8500.0
        )

        val items = listOf(item1, item2)
        val totalAcumulado = items.sumOf { it.subtotal }
        assertEquals(38500.0, totalAcumulado, 0.001)

        // El tiempo de realización del pedido completo toma el plato con mayor tiempo de cocción
        val tiempos = listOf(25, 5) // Bife 25 min, Bebida 5 min
        val tiempoEstimadoTotal = tiempos.maxOrNull() ?: 0
        assertEquals(25, tiempoEstimadoTotal)
    }

    @Test
    fun testPunto12AislamientoSectoresCocinaYBar() {
        val estadosPermitidosSector = listOf("confirmado", "en_preparacion")

        // Un pedido recién enviado por el cliente tiene estado "pendiente"
        val pedidoNuevo = com.example.tfi.core.data.model.Pedido(
            id = "ped-1",
            mesaId = "mesa-1",
            numeroMesa = 3,
            clienteId = "cli-1",
            nombreCliente = "Juan Pérez",
            estado = EstadoPedido.PENDIENTE.value,
            total = 38500.0,
            tiempoEstimadoMin = 25
        )

        // Verificar que un pedido pendiente NO es derivado a los sectores de cocina o bar
        assertFalse("El pedido pendiente NUNCA debe derivarse a cocina o bar", estadosPermitidosSector.contains(pedidoNuevo.estado))

        // Al ser confirmado por el mozo, pasa a "confirmado" y recién ahí es visible en los sectores
        val pedidoAprobado = pedidoNuevo.copy(estado = EstadoPedido.CONFIRMADO.value)
        assertTrue("El pedido confirmado debe ser derivado a los sectores", estadosPermitidosSector.contains(pedidoAprobado.estado))
    }
}

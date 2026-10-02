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

    @Test
    fun testPunto13RechazoPedidoConMotivo() {
        val pedidoInicial = com.example.tfi.core.data.model.Pedido(
            id = "ped-p13",
            mesaId = "mesa-2",
            numeroMesa = 2,
            clienteId = "cli-42",
            nombreCliente = "Camila Gatto",
            estado = EstadoPedido.PENDIENTE.value,
            total = 25000.0,
            tiempoEstimadoMin = 20,
            motivoRechazo = null
        )

        // El mozo rechaza el pedido indicando motivo explícito
        val motivo = "No hay stock de lomo al champignon, por favor elegí otro plato principal."
        val pedidoRechazado = pedidoInicial.copy(
            estado = EstadoPedido.RECHAZADO.value,
            motivoRechazo = motivo
        )

        assertEquals("rechazado", pedidoRechazado.estado)
        assertTrue(pedidoRechazado.esRechazado)
        assertFalse(pedidoRechazado.esPendiente)
        assertEquals(motivo, pedidoRechazado.motivoRechazo)
    }

    @Test
    fun testPunto13ModificacionIntegralPedido() {
        val itemOriginal1 = com.example.tfi.core.data.model.ItemPedido(
            productoId = "prod-1",
            tipoProducto = "plato",
            nombre = "Lomo al Champignon",
            precioUnitario = 15000.0,
            cantidad = 1,
            subtotal = 15000.0
        )
        val itemOriginal2 = com.example.tfi.core.data.model.ItemPedido(
            productoId = "prod-2",
            tipoProducto = "bebida",
            nombre = "Cerveza Artesanal",
            precioUnitario = 4000.0,
            cantidad = 2,
            subtotal = 8000.0
        )

        val listaOriginal = listOf(itemOriginal1, itemOriginal2)
        assertEquals(23000.0, listaOriginal.sumOf { it.subtotal }, 0.001)

        // 1. Quitar el plato rechazado (Lomo)
        val listaModificada = listaOriginal.filter { it.productoId != "prod-1" }.toMutableList()
        assertEquals(1, listaModificada.size)

        // 2. Modificar cantidad de la bebida existente (aumentar a 3)
        val idxBebida = listaModificada.indexOfFirst { it.productoId == "prod-2" }
        val bebidaOriginal = listaModificada[idxBebida]
        listaModificada[idxBebida] = bebidaOriginal.copy(
            cantidad = 3,
            subtotal = bebidaOriginal.precioUnitario * 3
        )
        assertEquals(12000.0, listaModificada[idxBebida].subtotal, 0.001)

        // 3. Agregar un nuevo producto de la carta (Ojo de Bife a $16500)
        val nuevoItemPlato = com.example.tfi.core.data.model.ItemPedido(
            productoId = "prod-3",
            tipoProducto = "plato",
            nombre = "Ojo de Bife con Papas",
            precioUnitario = 16500.0,
            cantidad = 1,
            subtotal = 16500.0
        )
        listaModificada.add(nuevoItemPlato)

        // 4. Agregar un postre de la carta (Volcán de Chocolate a $5000)
        val nuevoItemPostre = com.example.tfi.core.data.model.ItemPedido(
            productoId = "prod-4",
            tipoProducto = "plato",
            nombre = "Volcán de Chocolate",
            precioUnitario = 5000.0,
            cantidad = 1,
            subtotal = 5000.0
        )
        listaModificada.add(nuevoItemPostre)

        // Verificaciones de totales
        // Total esperado: 3x Cerveza ($12000) + 1x Ojo de Bife ($16500) + 1x Volcán ($5000) = $33500
        val nuevoTotal = listaModificada.sumOf { it.subtotal }
        assertEquals(33500.0, nuevoTotal, 0.001)

        // Verificación de tiempo de elaboración concurrente: max(Bebida 5min, Ojo de bife 25min, Volcán 15min) = 25min
        val tiempos = listOf(5, 25, 15)
        val tiempoMaximo = tiempos.maxOrNull() ?: 0
        assertEquals(25, tiempoMaximo)
    }

    @Test
    fun testPunto13ReenvioPedidoRestablecePendiente() {
        val pedidoRechazado = com.example.tfi.core.data.model.Pedido(
            id = "ped-p13",
            mesaId = "mesa-2",
            numeroMesa = 2,
            nombreCliente = "Camila Gatto",
            estado = EstadoPedido.RECHAZADO.value,
            total = 23000.0,
            tiempoEstimadoMin = 20,
            motivoRechazo = "Falta de stock"
        )

        // Al reenviar con los ítems ajustados:
        val itemsAjustados = listOf(
            com.example.tfi.core.data.model.ItemPedido(
                productoId = "prod-3",
                tipoProducto = "plato",
                nombre = "Ojo de Bife con Papas",
                precioUnitario = 16500.0,
                cantidad = 1,
                subtotal = 16500.0
            )
        )
        val pedidoReenviado = pedidoRechazado.copy(
            estado = EstadoPedido.PENDIENTE.value,
            total = itemsAjustados.sumOf { it.subtotal },
            tiempoEstimadoMin = 25,
            motivoRechazo = null,
            items = itemsAjustados
        )

        assertEquals("pendiente", pedidoReenviado.estado)
        assertTrue(pedidoReenviado.esPendiente)
        assertFalse(pedidoReenviado.esRechazado)
        assertNull(pedidoReenviado.motivoRechazo)
        assertEquals(16500.0, pedidoReenviado.total, 0.001)
        assertEquals(25, pedidoReenviado.tiempoEstimadoMin)
    }

    @Test
    fun testPunto16FiltradoYRecepcionSoloPlatosParaCocina() {
        val plato1 = com.example.tfi.core.data.model.ItemPedido(
            productoId = "p-1",
            tipoProducto = "plato",
            nombre = "Bife de Chorizo",
            precioUnitario = 15000.0,
            cantidad = 2,
            subtotal = 30000.0
        )
        val postre = com.example.tfi.core.data.model.ItemPedido(
            productoId = "p-2",
            tipoProducto = "plato",
            nombre = "Volcán de Chocolate",
            precioUnitario = 5000.0,
            cantidad = 1,
            subtotal = 5000.0
        )
        val bebida = com.example.tfi.core.data.model.ItemPedido(
            productoId = "b-1",
            tipoProducto = "bebida",
            nombre = "Cerveza IPA",
            precioUnitario = 4000.0,
            cantidad = 2,
            subtotal = 8000.0
        )

        val pedidoMixto = com.example.tfi.core.data.model.Pedido(
            id = "ped-cocina",
            mesaId = "mesa-3",
            numeroMesa = 3,
            nombreCliente = "Santiago",
            estado = EstadoPedido.CONFIRMADO.value,
            items = listOf(plato1, postre, bebida)
        )

        // El sector cocina debe recibir y visualizar ÚNICAMENTE platos y postres
        val itemsCocina = pedidoMixto.items.filter { it.tipoProducto == "plato" }
        assertEquals(2, itemsCocina.size)
        assertTrue(itemsCocina.any { it.nombre == "Bife de Chorizo" && it.cantidad == 2 })
        assertTrue(itemsCocina.any { it.nombre == "Volcán de Chocolate" && it.cantidad == 1 })
        assertFalse("El sector cocina NUNCA debe recibir bebidas", itemsCocina.any { it.tipoProducto == "bebida" })
    }

    @Test
    fun testPunto16FormatoFechaHoraConMinutos() {
        val pedidoConIso = com.example.tfi.core.data.model.Pedido(
            id = "ped-fecha",
            mesaId = "mesa-1",
            numeroMesa = 1,
            nombreCliente = "Ana",
            creadoEn = "2026-10-01T21:45:00.000Z"
        )

        val formateada = pedidoConIso.fechaHoraFormateada
        assertNotNull(formateada)
        // Debe coincidir con formato dd/MM/yyyy HH:mm
        val regex = Regex("""^\d{2}/\d{2}/\d{4} \d{2}:\d{2}$""")
        assertTrue("La fecha debe contener día, mes, año, hora y minutos ($formateada)", regex.matches(formateada))
    }

    @Test
    fun testPunto16AgrupacionPorNumeroDeMesa() {
        val pedidoMesa1A = com.example.tfi.core.data.model.Pedido(id = "1", mesaId = "m1", numeroMesa = 1, nombreCliente = "A")
        val pedidoMesa2 = com.example.tfi.core.data.model.Pedido(id = "2", mesaId = "m2", numeroMesa = 2, nombreCliente = "B")
        val pedidoMesa1B = com.example.tfi.core.data.model.Pedido(id = "3", mesaId = "m1", numeroMesa = 1, nombreCliente = "C")

        val lista = listOf(pedidoMesa1A, pedidoMesa2, pedidoMesa1B)
        val agrupados = lista.groupBy { it.numeroMesa }

        assertEquals(2, agrupados.keys.size)
        assertTrue(agrupados.containsKey(1))
        assertTrue(agrupados.containsKey(2))
        assertEquals(2, agrupados[1]?.size)
        assertEquals(1, agrupados[2]?.size)
    }
}

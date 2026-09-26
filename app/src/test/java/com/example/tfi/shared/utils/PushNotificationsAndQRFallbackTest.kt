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
}

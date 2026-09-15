package com.example.tfi.shared.utils

import org.junit.Assert.*
import org.junit.Test

class ValidatorsTest {

    @Test
    fun testDniValido() {
        assertNull(Validators.dni("12345678"))
        assertNull(Validators.dni("7654321"))
    }

    @Test
    fun testDniInvalido() {
        assertNotNull(Validators.dni(""))
        assertNotNull(Validators.dni("123456"))
        assertNotNull(Validators.dni("123456789"))
        assertNotNull(Validators.dni("1234abcd"))
    }

    @Test
    fun testCuilValidoEstandar() {
        // 20-12345678-6
        assertNull(Validators.cuil("20123456786"))
        assertNull(Validators.cuil("20-12345678-6"))

        // 27-12345678-0
        assertNull(Validators.cuil("27123456780"))
        assertNull(Validators.cuil("27-12345678-0"))
    }

    @Test
    fun testCuilAfipEspecialPrefijo23() {
        // DNI 10000005 masculino genera 23-10000005-9 según regla oficial AFIP
        val cuil23 = Validators.generarCuil("10000005", "M")
        assertEquals("23100000059", cuil23)
        assertNull(Validators.cuil(cuil23!!))
    }

    @Test
    fun testCuilInvalidoMensajeClaroConEsperado() {
        // 23-12345678 con módulo 11 da 5, pero si el usuario pone 9:
        val error = Validators.cuil("23123456789")
        assertNotNull(error)
        assertTrue(error!!.contains("5"))
        assertTrue(error.contains("23123456785"))
    }

    @Test
    fun testGenerarCuilMasculinoYFemenino() {
        val cuilM = Validators.generarCuil("12345678", "M")
        assertEquals("20123456786", cuilM)
        assertNull(Validators.cuil(cuilM!!))

        val cuilF = Validators.generarCuil("12345678", "F")
        assertEquals("27123456780", cuilF)
        assertNull(Validators.cuil(cuilF!!))
    }

    @Test
    fun testCalcularDigitoVerificador() {
        assertEquals(6, Validators.calcularDigitoVerificador("2012345678"))
        assertEquals(0, Validators.calcularDigitoVerificador("2712345678"))
        assertEquals(5, Validators.calcularDigitoVerificador("2312345678"))
    }

    @Test
    fun testDniParserFormatoConTramitePrimero() {
        val raw = "00543219876@GATTO@CATRIEL@M@38123456@A@15/04/1994@20/01/2018"
        val parsed = DniParser.parse(raw)
        assertNotNull(parsed)
        assertEquals("GATTO", parsed!!.apellido)
        assertEquals("CATRIEL", parsed.nombre)
        assertEquals("M", parsed.sexo)
        assertEquals("38123456", parsed.dni)
    }

    @Test
    fun testDniParserFormatoTradicional() {
        val raw = "PEREZ@JUAN@M@30123456@A@00123456789@10/10/1985@01/01/2015"
        val parsed = DniParser.parse(raw)
        assertNotNull(parsed)
        assertEquals("PEREZ", parsed!!.apellido)
        assertEquals("JUAN", parsed.nombre)
        assertEquals("M", parsed.sexo)
        assertEquals("30123456", parsed.dni)
    }

    @Test
    fun testPerfilRolDisplayTildesYEnes() {
        val perfilDueno = com.example.tfi.core.data.model.Perfil(
            nombres = "Maximiliano",
            apellidos = "Dueño",
            email = "dueno@test.com",
            rol = "dueno",
            estado = "aprobado"
        )
        assertEquals("Dueño", perfilDueno.rolNombreFormateado)
        assertEquals("DUEÑO", perfilDueno.rolDisplayUppercase)

        val perfilMetre = com.example.tfi.core.data.model.Perfil(
            nombres = "Nicolás",
            apellidos = "Metre",
            email = "metre@test.com",
            rol = "metre",
            estado = "aprobado"
        )
        assertEquals("MÈTRE", perfilMetre.rolDisplayUppercase)
    }

    @Test
    fun testPerfilSanitizacionCaracteresDañados() {
        val perfilDañado = com.example.tfi.core.data.model.Perfil(
            nombres = "Nicols",
            apellidos = "Dueo",
            email = "test@test.com",
            rol = "dueno",
            estado = "aprobado"
        )
        assertEquals("Nicolás Dueño", perfilDañado.nombreCompleto)
    }

    @Test
    fun testMesaUuidValidoPorDefecto() {
        val mesa = com.example.tfi.core.data.model.Mesa(
            numero = 10,
            cantidadComensales = 4,
            tipo = "estandar",
            disponibilidad = "libre",
            codigoQr = "QR_MESA_10"
        )
        assertNotNull(mesa.id)
        assertTrue(mesa.id.isNotEmpty())
        assertEquals(36, mesa.id.length) // UUID estándar
    }
}

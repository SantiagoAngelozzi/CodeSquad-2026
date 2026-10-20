package com.example.tfi.core.data.repository

import android.util.Log
import com.example.tfi.core.data.SupabaseClient
import com.example.tfi.core.data.model.Cuenta
import com.example.tfi.core.data.model.EstadoCuenta
import com.example.tfi.core.data.model.MontosCuenta
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object CuentaRepository {

    private const val TAG = "CuentaRepository"
    private val db get() = SupabaseClient.client
    private val cuentasLocales = mutableListOf<Cuenta>()

    private fun cachear(cuenta: Cuenta) {
        val idx = cuentasLocales.indexOfFirst { it.id == cuenta.id }
        if (idx != -1) cuentasLocales[idx] = cuenta else cuentasLocales.add(cuenta)
    }

    private fun ahoraIso(): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())

    suspend fun getPorEstadia(estadiaId: String): Cuenta? {
        return try {
            val remota = db.from("cuentas")
                .select { filter { eq("lista_espera_id", estadiaId) } }
                .decodeSingleOrNull<Cuenta>()
            if (remota != null) cachear(remota)
            remota
        } catch (e: Exception) {
            Log.e(TAG, "Error al consultar la cuenta de la estadía: ${e.message}", e)
            cuentasLocales.firstOrNull { it.listaEsperaId == estadiaId }
        }
    }

    suspend fun getPorId(id: String): Cuenta? {
        return try {
            val remota = db.from("cuentas")
                .select { filter { eq("id", id) } }
                .decodeSingleOrNull<Cuenta>()
            if (remota != null) cachear(remota)
            remota
        } catch (e: Exception) {
            Log.e(TAG, "Error al consultar la cuenta: ${e.message}", e)
            cuentasLocales.firstOrNull { it.id == id }
        }
    }

    suspend fun getPorEstado(estado: EstadoCuenta): List<Cuenta> {
        return try {
            db.from("cuentas")
                .select {
                    filter { eq("estado", estado.value) }
                    order("creado_en", Order.ASCENDING)
                }
                .decodeList<Cuenta>()
        } catch (e: Exception) {
            Log.e(TAG, "Error al consultar cuentas: ${e.message}", e)
            cuentasLocales.filter { it.estado == estado.value }
        }
    }

    /** Cuentas en cualquiera de los estados dados, en una sola consulta. Propaga el error (sin caché). */
    suspend fun getPorEstados(estados: List<EstadoCuenta>): List<Cuenta> =
        db.from("cuentas")
            .select {
                filter { isIn("estado", estados.map { it.value }) }
                order("creado_en", Order.ASCENDING)
            }
            .decodeList<Cuenta>()

    suspend fun crear(cuenta: Cuenta): Cuenta {
        val creada = db.from("cuentas")
            .insert(cuenta) { select() }
            .decodeSingle<Cuenta>()
        cachear(creada)
        return creada
    }

    suspend fun registrarPropina(id: String, porcentaje: Int, montos: MontosCuenta): Cuenta {
        db.from("cuentas")
            .update({
                set("propina_porcentaje", porcentaje)
                set("propina_monto", montos.propinaMonto)
                set("total", montos.total)
            }) {
                filter { eq("id", id) }
            }
        return getPorId(id) ?: throw IllegalStateException("No se encontró la cuenta")
    }

    suspend fun registrarPago(id: String): Cuenta {
        db.from("cuentas")
            .update({
                set("estado", EstadoCuenta.PAGADA_PENDIENTE.value)
                set("pagada_en", ahoraIso())
            }) {
                filter { eq("id", id) }
            }
        return getPorId(id) ?: throw IllegalStateException("No se encontró la cuenta")
    }

    suspend fun getUltimasConfirmadas(limite: Long = 10): List<Cuenta> {
        return try {
            db.from("cuentas")
                .select {
                    filter { eq("estado", EstadoCuenta.CONFIRMADA.value) }
                    order("confirmada_en", Order.DESCENDING)
                    limit(limite)
                }
                .decodeList<Cuenta>()
        } catch (e: Exception) {
            Log.e(TAG, "Error al consultar cuentas confirmadas: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun confirmarPago(id: String, mozoId: String): Cuenta {
        try {
            db.from("cuentas")
                .update({
                    set("estado", EstadoCuenta.CONFIRMADA.value)
                    if (mozoId.isNotBlank()) set("mozo_id", mozoId)
                    set("confirmada_en", ahoraIso())
                }) {
                    filter { eq("id", id) }
                }
        } catch (e: Exception) {
            val detalle = e.message.orEmpty()
            if (detalle.contains("pedidos sin entregar")) {
                throw IllegalStateException("No se puede confirmar el pago: hay pedidos sin entregar en la mesa.")
            }
            throw e
        }
        return getPorId(id) ?: throw IllegalStateException("No se encontró la cuenta")
    }
}

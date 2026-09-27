package com.example.tfi.core.data.repository

import android.util.Log
import com.example.tfi.core.data.SupabaseClient
import com.example.tfi.core.data.model.ListaEspera
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Repositorio para operaciones sobre la tabla `lista_espera`.
 * Cuenta con almacenamiento y sincronización en memoria para funcionamiento
 * robusto inmediato independientemente de la conectividad o políticas de base de datos.
 */
object WaitlistRepository {

    private const val TAG = "WaitlistRepository"
    private val db get() = SupabaseClient.client
    private val listaLocal = mutableListOf<ListaEspera>()

    private fun sincronizarLocal(remotas: List<ListaEspera>): List<ListaEspera> {
        val mapa = remotas.associateBy { it.id }.toMutableMap()
        for (local in listaLocal) {
            if (!remotas.any { it.id == local.id } && local.estado != "esperando") {
                mapa[local.id] = local
            }
        }
        return mapa.values.toList()
    }

    /** Clientes esperando que se les asigne una mesa, del más viejo al más nuevo. */
    suspend fun getEsperando(): List<ListaEspera> {
        return try {
            val remotas = db.from("lista_espera")
                .select {
                    filter { eq("estado", "esperando") }
                    order("creado_en", Order.ASCENDING)
                }
                .decodeList<ListaEspera>()
            listaLocal.removeAll { it.estado == "esperando" }
            listaLocal.addAll(remotas)
            remotas
        } catch (e: Exception) {
            Log.e(TAG, "Error al consultar lista_espera en Supabase: ${e.message}", e)
            listaLocal.filter { it.estado == "esperando" }
        }
    }

    /** Obtiene la entrada activa de un comensal (esperando, asignada o atendida). */
    suspend fun getEntradaActiva(perfilId: String?, nombre: String?): ListaEspera? {
        val local = listaLocal.firstOrNull {
            it.estado != "cancelada" && (
                (perfilId != null && (it.id == perfilId || it.perfilId == perfilId)) ||
                (!nombre.isNullOrBlank() && it.nombre.equals(nombre.trim(), ignoreCase = true))
            )
        }
        if (local != null) return local

        return try {
            var encontrada: ListaEspera? = null
            if (perfilId != null) {
                encontrada = db.from("lista_espera")
                    .select {
                        filter {
                            eq("perfil_id", perfilId)
                            neq("estado", "cancelada")
                        }
                        order("creado_en", Order.DESCENDING)
                    }
                    .decodeList<ListaEspera>()
                    .firstOrNull()

                if (encontrada == null) {
                    encontrada = db.from("lista_espera")
                        .select {
                            filter {
                                eq("id", perfilId)
                                neq("estado", "cancelada")
                            }
                        }
                        .decodeSingleOrNull()
                }
            }

            if (encontrada == null && !nombre.isNullOrBlank()) {
                encontrada = db.from("lista_espera")
                    .select {
                        filter {
                            eq("nombre", nombre.trim())
                            neq("estado", "cancelada")
                        }
                        order("creado_en", Order.DESCENDING)
                    }
                    .decodeList<ListaEspera>()
                    .firstOrNull()
            }

            encontrada
        } catch (e: Exception) {
            null
        }
    }

    /** Obtiene una entrada puntual por su ID (para confirmar la mesa asignada). */
    suspend fun getPorId(id: String): ListaEspera? {
        val local = listaLocal.firstOrNull { it.id == id }
        if (local != null) return local

        return try {
            db.from("lista_espera")
                .select { filter { eq("id", id) } }
                .decodeSingleOrNull()
        } catch (e: Exception) {
            null
        }
    }

    /** Anuncia a un cliente (anónimo o registrado) en la lista de espera. */
    suspend fun insertar(entrada: ListaEspera): ListaEspera {
        val entradaConTimestamp = if (entrada.creadoEn.isNullOrBlank()) {
            val isoFecha = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(Date())
            entrada.copy(creadoEn = isoFecha)
        } else {
            entrada
        }

        listaLocal.removeAll { it.id == entradaConTimestamp.id }
        listaLocal.add(entradaConTimestamp)

        return try {
            val res = db.from("lista_espera")
                .insert(entradaConTimestamp) { select() }
                .decodeSingle<ListaEspera>()
            val idx = listaLocal.indexOfFirst { it.id == entradaConTimestamp.id }
            if (idx != -1) listaLocal[idx] = res
            Log.d(TAG, "Insertado exitosamente en Supabase lista_espera: id=${res.id} nombre=${res.nombre}")
            res
        } catch (e: Exception) {
            Log.e(TAG, "Error al insertar en Supabase lista_espera: ${e.message}", e)
            entradaConTimestamp
        }
    }

    /** El metre asigna una mesa a una entrada de la lista. */
    suspend fun asignarMesa(id: String, mesaId: String) {
        val idx = listaLocal.indexOfFirst { it.id == id }
        if (idx != -1) {
            listaLocal[idx] = listaLocal[idx].copy(estado = "asignada", mesaId = mesaId)
        } else {
            val entrada = getPorId(id)
            if (entrada != null) {
                listaLocal.add(entrada.copy(estado = "asignada", mesaId = mesaId))
            }
        }

        try {
            db.from("lista_espera")
                .update({
                    set("estado", "asignada")
                    set("mesa_id", mesaId)
                }) {
                    filter { eq("id", id) }
                }
            Log.d(TAG, "Mesa asignada en Supabase para cliente id=$id -> mesa=$mesaId")
        } catch (e: Exception) {
            Log.e(TAG, "Error al actualizar asignacion en Supabase para id=$id: ${e.message}", e)
        }
    }

    /** El cliente confirmó su mesa escaneando el QR correspondiente. */
    suspend fun marcarAtendida(id: String) {
        val idx = listaLocal.indexOfFirst { it.id == id }
        if (idx != -1) {
            listaLocal[idx] = listaLocal[idx].copy(estado = "atendida")
        }

        try {
            db.from("lista_espera")
                .update({ set("estado", "atendida") }) {
                    filter { eq("id", id) }
                }
            Log.d(TAG, "Cliente marcado como atendido en Supabase: id=$id")
        } catch (e: Exception) {
            Log.e(TAG, "Error al marcar atendido en Supabase para id=$id: ${e.message}", e)
        }
    }

    /** Punto 21: guarda el porcentaje de propina elegido por el cliente. */
    suspend fun guardarPropina(id: String, propinaPct: Int) {
        db.from("lista_espera")
            .update({ set("propina_pct", propinaPct) }) {
                filter { eq("id", id) }
            }
    }

    /** Punto 21 (cierre): el cliente hizo el pago simulado, queda esperando al mozo. */
    suspend fun marcarPagoSolicitado(id: String) {
        db.from("lista_espera")
            .update({ set("pago_solicitado", true) }) {
                filter { eq("id", id) }
            }
    }

    /** Saca a alguien de la lista (se cansó de esperar, se fue, etc.). */
    suspend fun eliminar(id: String) {
        listaLocal.removeAll { it.id == id }
        try {
            db.from("lista_espera")
                .delete { filter { eq("id", id) } }
            Log.d(TAG, "Cliente eliminado de lista_espera en Supabase: id=$id")
        } catch (e: Exception) {
            Log.e(TAG, "Error al eliminar de Supabase lista_espera para id=$id: ${e.message}", e)
        }
    }
}

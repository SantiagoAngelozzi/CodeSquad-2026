package com.example.tfi.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Roles disponibles en el sistema.
 * Valores exactos del tipo USER-DEFINED `rol_usuario` en Supabase.
 */
enum class Rol(val value: String) {
    DUENIO("dueno"),                         // sin ñ en la DB
    SUPERVISOR("supervisor"),
    METRE("metre"),
    MOZO("mozo"),
    COCINERO("cocinero"),
    CANTINERO("cantinero"),
    CLIENTE_REGISTRADO("cliente_registrado"),
    CLIENTE_ANONIMO("cliente_anonimo");

    companion object {
        fun fromValue(value: String): Rol =
            entries.firstOrNull { it.value == value } ?: CLIENTE_REGISTRADO
    }
}

/**
 * Estado de un cliente en el sistema (usado para el flujo de aprobación).
 */
enum class EstadoCliente(val value: String) {
    PENDIENTE("pendiente"),
    APROBADO("aprobado"),
    RECHAZADO("rechazado");

    companion object {
        fun fromValue(value: String): EstadoCliente =
            entries.firstOrNull { it.value == value } ?: PENDIENTE
    }
}

/**
 * Mapea la tabla `public.perfiles` de Supabase.
 * Representa tanto empleados como clientes registrados.
 */
@Serializable
data class Perfil(
    val id: String = java.util.UUID.randomUUID().toString(),
    @SerialName("auth_user_id") val authUserId: String? = null,
    val nombres: String,
    val apellidos: String,
    val dni: String? = null,
    val cuil: String? = null,
    val email: String,
    val rol: String,
    val estado: String,
    @SerialName("foto_url") val fotoUrl: String? = null,
    @SerialName("creado_en") val creadoEn: String? = null
) {
    val rolEnum: Rol get() = Rol.fromValue(rol)
    val estadoEnum: EstadoCliente get() = EstadoCliente.fromValue(estado)
    val nombresSanitizados: String get() = nombres
        .replace("Nicols", "Nicolás")
        .replace("Nicol\uFFFDs", "Nicolás")
        .replace("Maximiliano", "Maximiliano")
    val apellidosSanitizados: String get() = apellidos
        .replace("Dueo", "Dueño")
        .replace("Due\uFFFDo", "Dueño")
    val nombreCompleto: String get() = "$nombresSanitizados $apellidosSanitizados"
    val rolNombreFormateado: String get() = when (rol.lowercase()) {
        "dueno" -> "Dueño"
        "supervisor" -> "Supervisor"
        "metre" -> "Mètre"
        "mozo" -> "Mozo"
        "cocinero" -> "Cocinero"
        "cantinero" -> "Cantinero"
        "cliente_registrado" -> "Cliente Registrado"
        "cliente_anonimo" -> "Cliente Anónimo"
        else -> rol.replace("_", " ").replaceFirstChar { it.uppercase() }
    }
    val rolDisplayUppercase: String get() = when (rol.lowercase()) {
        "dueno" -> "DUEÑO"
        "supervisor" -> "SUPERVISOR"
        "metre" -> "MÈTRE"
        "mozo" -> "MOZO"
        "cocinero" -> "COCINERO"
        "cantinero" -> "CANTINERO"
        "cliente_registrado" -> "CLIENTE REGISTRADO"
        "cliente_anonimo" -> "CLIENTE ANÓNIMO"
        else -> rol.replace("_", " ").uppercase()
    }
    val esEmpleado: Boolean get() = rolEnum != Rol.CLIENTE_REGISTRADO && rolEnum != Rol.CLIENTE_ANONIMO
    val esCliente: Boolean get() = !esEmpleado
}

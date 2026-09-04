package com.example.tfi.core.data.model

/**
 * Interfaz base para productos del establecimiento (Platos y Bebidas).
 */
interface Producto {
    val id: String
    val nombre: String
    val descripcion: String
    val tiempoElaboracionMin: Int
    val precio: Double
    val foto1Url: String?
    val foto2Url: String?
    val foto3Url: String?
    val activo: Boolean
}

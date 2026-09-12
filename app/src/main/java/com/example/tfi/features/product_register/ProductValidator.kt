package com.example.tfi.features.product_register

import android.net.Uri

object ProductValidator {

    data class ValidationResult(
        val errorNombre: String? = null,
        val errorDescripcion: String? = null,
        val errorTiempo: String? = null,
        val errorPrecio: String? = null,
        val errorFotos: String? = null,
        val isValid: Boolean = false
    )

    fun validate(
        nombre: String,
        descripcion: String,
        tiempo: String,
        precio: String,
        fotos: List<Uri?>
    ): ValidationResult {
        var errorNombre: String? = null
        var errorDescripcion: String? = null
        var errorTiempo: String? = null
        var errorPrecio: String? = null
        var errorFotos: String? = null

        // Nombre
        if (nombre.trim().isBlank()) {
            errorNombre = "El nombre es obligatorio."
        } else if (nombre.trim().length < 3) {
            errorNombre = "El nombre debe tener al menos 3 caracteres."
        }

        // Descripción
        if (descripcion.trim().isBlank()) {
            errorDescripcion = "La descripción es obligatoria."
        } else if (descripcion.trim().length < 10) {
            errorDescripcion = "La descripción debe tener al menos 10 caracteres."
        }

        // Tiempo
        val tiempoInt = tiempo.trim().toIntOrNull()
        if (tiempo.trim().isBlank()) {
            errorTiempo = "El tiempo de elaboración es obligatorio."
        } else if (tiempoInt == null || tiempoInt <= 0) {
            errorTiempo = "El tiempo debe ser un número mayor a 0."
        }

        // Precio
        val precioDouble = precio.trim().toDoubleOrNull()
        if (precio.trim().isBlank()) {
            errorPrecio = "El precio es obligatorio."
        } else if (precioDouble == null || precioDouble <= 0.0) {
            errorPrecio = "El precio debe ser mayor a $0.00."
        }

        // Fotos — Se requieren las 3 obligatorias
        val fotosValidas = fotos.filterNotNull()
        if (fotosValidas.size < 3) {
            errorFotos = "Se requieren las 3 fotos del producto (${fotosValidas.size}/3 cargadas)."
        }

        val isValid = errorNombre == null && 
                      errorDescripcion == null && 
                      errorTiempo == null && 
                      errorPrecio == null && 
                      errorFotos == null

        return ValidationResult(
            errorNombre, errorDescripcion, errorTiempo, errorPrecio, errorFotos, isValid
        )
    }
}

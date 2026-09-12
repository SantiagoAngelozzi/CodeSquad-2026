package com.example.tfi.shared.utils

object Validators {
	private val nombreRegex = Regex("^[\\p{L}]+(?:[ '-][\\p{L}]+)*$")
	private val emailRegex = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

	fun nombre(valor: String, etiqueta: String): String? = when {
		valor.isBlank() -> "$etiqueta no puede estar vacío."
		valor.trim().length !in 2..60 -> "$etiqueta debe tener entre 2 y 60 caracteres."
		!nombreRegex.matches(valor.trim()) -> "$etiqueta sólo puede contener letras y espacios."
		else -> null
	}

	fun dni(valor: String): String? =
		if (valor.matches(Regex("\\d{7,8}"))) null
		else "El DNI debe tener entre 7 y 8 números."

	fun cuil(valor: String): String? {
		val limpio = valor.filter(Char::isDigit)
		if (!limpio.matches(Regex("\\d{11}"))) return "El CUIL debe tener 11 números."

		val factores = intArrayOf(5, 4, 3, 2, 7, 6, 5, 4, 3, 2)
		val suma = limpio.take(10).mapIndexed { indice, digito ->
			digito.digitToInt() * factores[indice]
		}.sum()
		val resultado = 11 - (suma % 11)
		val verificador = when (resultado) {
			11 -> 0
			10 -> return "El CUIL no tiene un dígito verificador válido."
			else -> resultado
		}
		return if (verificador == limpio.last().digitToInt()) null
		else "El dígito verificador del CUIL no es válido."
	}

	fun email(valor: String): String? = when {
		valor.isBlank() -> "El correo electrónico no puede estar vacío."
		!emailRegex.matches(valor.trim()) -> "El formato del correo electrónico no es válido."
		else -> null
	}

	fun contrasenia(valor: String): String? =
		if (valor.length >= 8) null else "La contraseña debe tener al menos 8 caracteres."
}

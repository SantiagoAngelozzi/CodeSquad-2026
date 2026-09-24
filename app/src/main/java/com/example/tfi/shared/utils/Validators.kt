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

	/**
	 * Calcula el dígito verificador Módulo 11 para los primeros 10 dígitos de un CUIL/CUIT.
	 * Retorna el dígito verificador (0..9) o null si la suma % 11 es 1 (caso en que AFIP requiere prefijo alternativo).
	 */
	fun calcularDigitoVerificador(primeros10: String): Int? {
		val limpio = primeros10.filter(Char::isDigit)
		if (limpio.length != 10) return null
		val factores = intArrayOf(5, 4, 3, 2, 7, 6, 5, 4, 3, 2)
		val suma = limpio.mapIndexed { indice, digito ->
			digito.digitToInt() * factores[indice]
		}.sum()
		return when (val resultado = 11 - (suma % 11)) {
			11 -> 0
			10 -> null
			else -> resultado
		}
	}

	/**
	 * Genera un CUIL oficial completo (11 dígitos) a partir del DNI y sexo,
	 * aplicando la regla oficial de AFIP (Módulo 11 y prefijo 23 si suma % 11 == 1).
	 * [sexo]: "M", "F" u opcional (default "M" -> prefijo 20).
	 */
	fun generarCuil(dni: String, sexo: String? = null): String? {
		val dniLimpio = dni.filter(Char::isDigit)
		if (dniLimpio.length !in 7..8) return null
		val dni8 = dniLimpio.padStart(8, '0')
		val prefijoBase = if (sexo?.trim()?.uppercase() == "F") "27" else "20"
		val factores = intArrayOf(5, 4, 3, 2, 7, 6, 5, 4, 3, 2)
		val suma = (prefijoBase + dni8).mapIndexed { indice, digito ->
			digito.digitToInt() * factores[indice]
		}.sum()
		val resto = suma % 11
		return when (resto) {
			0 -> "$prefijoBase${dni8}0"
			1 -> if (prefijoBase == "20") "23${dni8}9" else "23${dni8}4"
			else -> "$prefijoBase$dni8${11 - resto}"
		}
	}

	fun cuil(valor: String): String? {
		val limpio = valor.filter(Char::isDigit)
		if (!limpio.matches(Regex("\\d{11}"))) return "El CUIL debe tener 11 números."

		val primeros10 = limpio.take(10)
		val verificadorEsperado = calcularDigitoVerificador(primeros10)
			?: return "El prefijo utilizado no admite dígito verificador para este DNI según AFIP (debe usarse prefijo 23)."

		val digitoIngresado = limpio.last().digitToInt()
		return if (verificadorEsperado == digitoIngresado) null
		else "Dígito verificador inválido. Para este CUIL debe terminar en $verificadorEsperado (ej: $primeros10$verificadorEsperado)."
	}

	fun email(valor: String): String? = when {
		valor.isBlank() -> "El correo electrónico no puede estar vacío."
		!emailRegex.matches(valor.trim()) -> "El formato del correo electrónico no es válido."
		else -> null
	}

	fun contrasenia(valor: String): String? =
		if (valor.length >= 8) null else "La contraseña debe tener al menos 8 caracteres."
}

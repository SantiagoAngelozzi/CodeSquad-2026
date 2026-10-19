package com.example.tfi.core.theme

import androidx.compose.ui.graphics.Color

// =====================================================
// Paleta de colores - CodeSquad TFI 2026
// Estética: restaurante cálido, sin blanco/negro puro,
// contraste nítido, SIN modo oscuro.
// =====================================================

// --- Colores principales de la marca ---
/** Fondo central y base general de la app. */
val CremaClaro = Color(0xFFF4E2CD)

/** Texto principal, contornos, íconos. Nunca usar negro puro (#000). */
val MarronOscuro = Color(0xFF21120B)

/** Color primario / acción / énfasis. */
val NaranjaTermacota = Color(0xFFBE4822)

/** Secundario / bordes / sombras / tarjetas. */
val BeigeTostado = Color(0xFFDEB285)

/** Usado solo en detalles del gorro. NO usar como fondo de pantalla. */
val BlancoDetalle = Color(0xFFFFFFFF)

// --- Derivados de estado ---
/** Fondo de superficie (cards, formularios): crema más oscuro. */
val SuperficieCarta = Color(0xFFEDD3B8)

/** Fondo de superficie oscuro (cards de imagen, pickers): tono más profundo para contraste. */
val SuperficieCartaOscura = Color(0xFFCBA880)

/** Fondo de la app ligeramente más profundo que el crema puro. */
val FondoApp = Color(0xFFF4E2CD)

/** Error / destructivo: tono rojo profundo cálido. */
val ErrorRojo = Color(0xFF8B1A0A)

/** Éxito: verde oliva cálido, compatible con la paleta. */
val ExitoVerde = Color(0xFF4A6741)

/** Texto sobre fondo claro (crema): marrón oscuro. */
val TextoPrimario = MarronOscuro

/** Texto secundario / hints: beige más oscuro. */
val TextoSecundario = Color(0xFF6B4A2A)

/** Color de contorno de campos de texto. */
val Contorno = BeigeTostado

/** Color del botón primario (acciones principales). */
val BotonPrimario = NaranjaTermacota

/** Texto sobre botón primario (alto contraste). */
val TextoSobreBoton = CremaClaro

val AmarilloPresente = Color(0xFFCC9A2B)

val GrisAusente = Color(0xFF7A6A5B)

val Dorado = Color(0xFFA67C00)

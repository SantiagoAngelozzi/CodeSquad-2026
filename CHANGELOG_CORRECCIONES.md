# Registro Integral de Mejoras y Correcciones (Sprints 1 y 2)

Este documento detalla todas las correcciones, mejoras de interfaz, nuevas funcionalidades y ajustes de experiencia de usuario desarrollados durante la jornada, organizados para su integración directa en el `README.md` del proyecto.

---

## 📋 Resumen General de Cambios

- **Ramas de trabajo:**
  - `correcciones_s1` (Commit `13ab280`): Correcciones de UI, fuentes, carrusel y barra de pedidos.
  - `feat/correcciones_s2` (Commits `7458e46`, `0323eb4`, `12a6b29`, `4e6c1e0`): Funcionalidades de Dueño/Supervisor, Reels en cartas, BackHandler, formularios optimizados y fixes de layout.
  - **Rama de despliegue:** Sincronizado y publicado en `test/pre-deploy`.

---

## 🎨 1. Mejoras de Interfaz, Estilo y Accesibilidad

### 1.1 Tipografía y Legibilidad General
- Se incrementó el tamaño de fuentes en toda la aplicación (títulos principales a 20-22sp, subtítulos y textos informativos a 14-16sp).
- Soporte estricto para caracteres en español: sanitización de nombres en perfiles con tildes y letra **Ñ** (`Dueño`, `Nicolás`, etc.).
- Se corrigió el nombre de rol en toda la interfaz para que siempre figure **Dueño** (en lugar de "Dueo").

### 1.2 Splash Screen y Presentación
- Unificación del color de fondo del Splash dinámico con el estético institucional (`FondoApp` / Marrón Oscuro).
- Textos de carga ampliados y centrados para una transición visual suave y profesional.
- Corrección del Spinner de carga corporativo: ahora incluye el isotipo de la empresa y no corta los textos descriptivos.

### 1.3 Pantalla de Login y Speed Dial
- Mensaje y diálogo de error estilizado ante credenciales incorrectas, con vibración háptica de advertencia.
- Se amplió el tamaño de los botones radiales del Speed Dial (ingreso rápido) para facilitar la pulsación táctil.
- Se redujo el espaciado vacío en la parte inferior de la pantalla y se incorporó el componente visual de la **Bandera Argentina** bajo la leyenda institucional.

---

## 🔄 2. Navegación y Control del Usuario

### 2.1 Botón "Volver Atrás" Unificado
- Creación del componente reutilizable `BotonVolverAtras`: ícono de flecha negra minimalista con feedback táctil.
- Se estandarizó en todas las pantallas secundarias de la aplicación (aprobación de clientes, alta de empleados, alta de mesas, listado de mesas, cartas de platos y bebidas, etc.), eliminando los botones heterogéneos que decían "VOLVER".

### 2.2 Botón Físico / Gesto Atrás del Celular (`BackHandler`)
- Integración nativa de `BackHandler` en `MainActivity`.
- Al pulsar el botón o realizar el gesto de atrás del dispositivo dentro de cualquier submódulo, la app regresa al menú principal (`Home`) del perfil activo en lugar de cerrarse o expulsar al usuario. Pulsar atrás desde el `Home` regresa al `Login`.

---

## 🍽️ 3. Cartas de Platos y Bebidas

### 3.1 Navegación Vertical estilo Reels de Instagram
- Se migró el listado continuo a un **`VerticalPager`** con snap vertical:
  - Cada producto ocupa una página completa y centrada, sin cortarse en los extremos.
  - Al realizar scroll vertical suave o enérgico, avanza o retrocede de a una carta a la vez.

### 3.2 Diseño Alargado y Proporcionado
- Se alargó la tarjeta verticalmente (carrusel de fotografías a **`260.dp`**, esquinas redondeadas de `18.dp`, padding vertical de `20.dp` y espaciados internos de `14.dp`), evitando tarjetas achatadas.
- Separación visual de la barra superior mediante sombra y bordes sutiles para eliminar cualquier efecto de fusión.

### 3.3 Indicadores y Flechas Orientativas
- **Flechita superior sutil (`KeyboardArrowUp`)**: visible a partir de la segunda carta indicando que se puede subir.
- **Flechita inferior sutil (`KeyboardArrowDown`)**: visible hasta la anteúltima carta indicando que se puede bajar.
- **Indicador numérico de posición**: Píldora estilizada con separación cómoda de **`12.dp`** bajo la carta mostrando la posición exacta en tiempo real (ej. `1 / 25`).

### 3.4 Carrusel de Fotos por Producto
- Carrusel horizontal interactivo que muestra una fotografía a la vez con puntos indicadores inferiores para alternar entre las 3 fotos del plato o bebida.
- Diálogo de visualización a pantalla completa con zoom táctil al hacer click sobre cualquier foto.

### 3.5 Barra Inferior Fija de Pedido Acumulado
- Barra inferior persistente (`Sticky Bottom Bar`) que muestra:
  - **Tiempo estimado del pedido**: Calculado en base al producto de elaboración más largo de la selección.
  - **Importe total acumulado**: Suma en tiempo real con selector dinámico de cantidades (+/-).

---

## 👔 4. Módulo de Dueño y Supervisor (Acciones Reales y Persistencia)

### 4.1 Agregar Empleado
- Corrección integral del lector y parser de DNI (soporte para códigos PDF417 de formato estándar de 8-9 campos y formatos extendidos de 15 campos), mapeando correctamente nombre, apellido, DNI y CUIL sin desfases.
- Formulario condensado y optimizado con cuadro de previsualización de fotografía tomado por la cámara notablemente más amplio.
- Persistencia real en Supabase con generación de UUID único, alta en base de datos y sincronización optimista en memoria.

### 4.2 Aprobación y Rechazo de Clientes
- Gestión real de solicitudes pendientes con actualización inmediata en el listado y persistencia en base de datos.
- **Botón de testing rápido:** Se incluyó el botón **`+ Generar solicitud de prueba`** con diseño de ancho completo y texto nítido sin recortes, permitiendo probar el ciclo completo de aprobación/rechazo en vivo.

### 4.3 Alta de Mesa
- Eliminación de la vista previa del código QR en el formulario para evitar sobrecarga visual (la lógica de backend sigue generando el código automáticamente).
- Contenedor interactivo de foto ampliado hacia abajo a **`280.dp`**, con soporte para cámara y selector de cambio de imagen.
- Manejo inteligente del teclado con **`imePadding()`**, **`navigationBarsPadding()`** y **`verticalScroll()`**: al escribir el número de mesa o comensales, el formulario se desplaza cómodamente sin tapar controles.
- Persistencia con generación de UUID válido.

### 4.4 Listado y Ocupación de Mesas
- **Ocupación real e instantánea**: Los botones alternan de inmediato entre *"Ocupar"* y *"Liberar"* reflejando los estados `LIBRE` y `OCUPADA` con badges dinámicos en verde y rojo.
- **Corrección de layout de tarjetas:** Se corrigió el componente `CustomButton` para respetar anchos fijos, garantizando que el texto de la mesa, comensales y estado se muestre en una sola fila horizontal espaciosa y sin quiebres de texto.

---

## 📝 5. Alta de Platos y Bebidas (Cocinero y Cantinero)

- El cuadro de texto para la descripción del producto fue ampliado sustancialmente (`minLines = 5, maxLines = 8, heightIn(min = 150.dp)`).
- Se optimizó el margen inferior por debajo del botón *"Registrar"* (reducido a 16dp cómodos), permitiendo ver y pulsar el botón sin scroll innecesario.

---

## 🛠️ 6. Base de Datos y Scripts de Migración

- Script SQL idempotente: [`supabase/migrations/20260914_fix_sprint2_permissions.sql`](file:///home/cgatto/Documentos/UTN/c2_2026/TFI_CodeSquad_Proyecto/supabase/migrations/20260914_fix_sprint2_permissions.sql).
  - Políticas de seguridad RLS (`GRANT` y `POLICY`) para permitir `INSERT` y `UPDATE` anónimos/autenticados en `perfiles` y `mesas`.
  - Normalización de datos con tildes y eñes en la tabla `perfiles`.

---

## ✅ 7. Verificación de Calidad

- **Tests unitarios:** `./gradlew testDebugUnitTest` ➔ **BUILD SUCCESSFUL** (24 tareas, 0 fallos).
- **Compilación de aplicación:** `./gradlew assembleDebug` ➔ **BUILD SUCCESSFUL** (36 tareas, APK debug generado).
- **Control de versiones:** Commits consolidados y sincronizados en la rama remota **`test/pre-deploy`** (`git@github.com:SantiagoAngelozzi/CodeSquad-2026.git`).

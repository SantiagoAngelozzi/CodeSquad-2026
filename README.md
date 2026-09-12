# TFI CodeSquad - 2026

> Aplicación de gestión de restaurante "Sabores" – UTN Avellaneda – Tecnicatura Universitaria en Programación

---

## Tecnologías utilizadas

- **Lenguaje:** Kotlin
- **UI:** Jetpack Compose + Material 3
- **Backend:** Supabase (Auth + Database + Storage)
- **Cámara:** CameraX
- **QR:** ZXing / MLKit
- **IDE:** Android Studio

---

## Integrantes del equipo

| # | Apellidos y Nombres | Rol | 
|---|---------------------|-----|
| 1 | Angelozzi Santiago | Líder | 
| 2 | Gatto Catriel | Desarrollador | 
| 3 | Famozo Luca | Desarrollador | 
| 4 | Schmidt Tobias | Desarrollador | 

---

## Estado de tareas

### Preparación Inicial

| Tarea | Estado | Responsable |
|-------|--------|-------------|
| Creación de repositorio y README| ✅ Completo | Angelozzi Santiago |
| Configurar Supabase (esquema + seed) | ✅ Completo | Angelozzi Santiago |
| Usuarios de ingreso rápido (7 perfiles) | ✅ Completo | Angelozzi Santiago |
| Ícono de la aplicación | ✅ Completo | Angelozzi Santiago |
| Definir paleta de colores | ✅ Completo | Gatto Catriel |
| Componente Spinner personalizado con logo | ✅ Completo | Gatto Catriel |
| Login funcional + validaciones | ✅ Completo | Gatto Catriel |
| Botones de ingreso rápido | ✅ Completo | Gatto Catriel |
| Cierre de sesión | ✅ Completo | Gatto Catriel |
| Lector de QR y QR de DNI | ✅ Completo | Famozo Luca |
| Generador/imagenes de códigos QR | ✅ Completo | Famozo Luca |
| Configurar Push Notifications (FCM)| ⬜ Pendiente | Schmidt Tobias |
| Service de envio automatico de mails | ⬜ Pendiente | Schmidt Tobias |
| Splash Screen (estática y animada) con sonido de inicio/cierre | ✅ Completo | Schmidt Tobias |

### Puntos funcionales (1 al 5)

| Punto | Módulo                   | Estado      | Responsable        | Fecha inicio | Fecha fin  | Branch                     |
| ----- | ------------------------ | ----------- | ------------------ | ------------ | ---------- | -------------------------- |
| 1     | Agregar un empleado      | ⬜ Pendiente | Angelozzi Santiago | <!-- TODO --> | <!-- TODO --> | `feature/punto-1-empleado` |
| 2     | Agregar un nuevo plato   | ⬜ Pendiente | Gatto Catriel      | <!-- TODO --> | <!-- TODO --> | `feature/punto-2-plato`    |
| 3     | Agregar una nueva bebida | ⬜ Pendiente | Gatto Catriel      | <!-- TODO --> | <!-- TODO --> | `feature/punto-3-bebida`   |
| 4     | Agregar una nueva mesa   | ⬜ Pendiente | Famozo Luca        | <!-- TODO --> | <!-- TODO --> | `feature/punto-4-mesa`     |
| 5     | Registrar un cliente     | ⬜ Pendiente | Schmidt Tobias     | <!-- TODO --> | <!-- TODO --> | `feature/punto-5-cliente`  |

---

## Índice de imágenes

### Ícono de la aplicación

<img width="1312" height="1199" alt="icono" src="https://github.com/user-attachments/assets/b91b6726-3f44-4a51-8abc-d896b7591414" />

### Paleta de colores

<img width="1774" height="887" alt="PaletaColores" src="https://github.com/user-attachments/assets/28f56a29-fc3e-42d4-8f3c-3f5a11b1dc5d" />

### Pantallas de presentación (Splash)

<img width="720" height="1414" alt="image" src="https://github.com/user-attachments/assets/ea1a520a-e632-4d68-bbaf-788f9acb944c" />

### Login e ingreso rápido

<img width="720" height="1436" alt="image" src="https://github.com/user-attachments/assets/8540a384-ed73-437f-8b81-b9fde87148a9" />

### Punto 1 - Agregar empleado

<!-- TODO: ![Formulario empleado](docs/screenshots/punto1_agregar_empleado.png) -->

### Punto 2 - Agregar plato

<!-- TODO: ![Formulario plato](docs/screenshots/punto2_agregar_plato.png) -->
<!-- TODO: ![Listado platos](docs/screenshots/punto2_listado_platos.png) -->

### Punto 3 - Agregar bebida

<!-- TODO: ![Formulario bebida](docs/screenshots/punto3_agregar_bebida.png) -->
<!-- TODO: ![Listado bebidas](docs/screenshots/punto3_listado_bebidas.png) -->

### Punto 4 - Agregar mesa

<!-- TODO: ![Formulario mesa](docs/screenshots/punto4_agregar_mesa.png) -->
<!-- TODO: ![Listado mesas](docs/screenshots/punto4_listado_mesas.png) -->

### Punto 5 - Registro de cliente

<!-- TODO: ![Registro cliente](docs/screenshots/punto5_registro_cliente.png) -->

---

## Códigos QR

### QR de ingreso al local

<p>
  <strong>Ingreso al local</strong><br>
  <img src="docs/qrs/qr_ingreso_local.png" width="150">
</p>

### QRs de mesas

<table>
  <tr>
    <td align="center">
      <strong>Mesa 1</strong><br>
      <img src="docs/qrs/qr_mesas/qr_mesa_1.png" width="150">
    </td>
    <td align="center">
      <strong>Mesa 2</strong><br>
      <img src="docs/qrs/qr_mesas/qr_mesa_2.png" width="150">
    </td>
    <td align="center">
      <strong>Mesa 3</strong><br>
      <img src="docs/qrs/qr_mesas/qr_mesa_3.png" width="150">
    </td>
    <td align="center">
      <strong>Mesa 4</strong><br>
      <img src="docs/qrs/qr_mesas/qr_mesa_4.png" width="150">
    </td>
    <td align="center">
      <strong>Mesa 5</strong><br>
      <img src="docs/qrs/qr_mesas/qr_mesa_5.png" width="150">
    </td>
  </tr>
</table>

### QRs de propinas

<table>
  <tr>
    <td align="center">
      <strong>Malo 0%</strong><br>
      <img src="docs/qrs/qr_propinas/qr_propina_0.png" width="150">
    </td>
    <td align="center">
      <strong>Regular 5%</strong><br>
      <img src="docs/qrs/qr_propinas/qr_propina_5.png" width="150">
    </td>
    <td align="center">
      <strong>Bueno 10%</strong><br>
      <img src="docs/qrs/qr_propinas/qr_propina_10.png" width="150">
    </td>
    <td align="center">
      <strong>Muy Bueno 15%</strong><br>
      <img src="docs/qrs/qr_propinas/qr_propina_15.png" width="150">
    </td>
    <td align="center">
      <strong>Excelente 20%</strong><br>
      <img src="docs/qrs/qr_propinas/qr_propina_20.png" width="150">
    </td>
  </tr>
</table>

---

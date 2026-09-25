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
| Configurar Push Notifications (FCM)| ✅ Completo | Schmidt Tobias |
| Service de envio automatico de mails | ✅ Completo | Schmidt Tobias |
| Splash Screen (estática y animada) con sonido de inicio/cierre | ✅ Completo | Schmidt Tobias |

### Puntos funcionales (Sprint 1, 2 y 3)

| Punto | Módulo                                               | Estado      | Branch                      |
| ----- | ---------------------------------------------------- | ----------- | --------------------------- |
| 1     | Agregar un empleado                                  | ✅ Completo | `punto-1-empleado`          |
| 2     | Agregar un nuevo plato                               | ✅ Completo | `test/pre-deploy`           |
| 3     | Agregar una nueva bebida                             | ✅ Completo | `test/pre-deploy`           |
| 4     | Agregar una nueva mesa                               | ✅ Completo | `feature/mesas`             |
| 5     | Registrar un cliente (formulario con foto + QR DNI)  | ✅ Completo | `feat/correcciones_sprint3` |
| 6     | Ver listado de clientes pendientes + push notif      | ✅ Completo | `feat/correcciones_sprint3` |
| 7     | Dueño rechaza cliente + correo con logo institucional| ✅ Completo | `feat/correcciones_sprint3` |
| 8     | Dueño acepta cliente + correo + cliente puede loguear| ✅ Completo | `feat/correcciones_sprint3` |
| 9     | Ingreso cliente anónimo (nombre + foto) + QR espera  | ✅ Completo | `feat/correcciones_sprint3` |
| 10    | Mètre asigna mesa a cliente + push + escaneo QR mesa | ✅ Completo | `feat/correcciones_sprint3` |
| 11    | Ver carta al escanear QR mesa + chat con mozo        | ✅ Completo | `feat/correcciones_sprint3` |
| 12    | Pedido con cantidades + acumulador siempre visible   | ✅ Completo | `feat/correcciones_sprint3` |
| 13    | Mozo rechaza pedido -> cliente modifica comanda      | ✅ Completo | `feat/correcciones_sprint3` |

---

## Índice de imágenes

<table>
<tr>
<td align="center" width="50%">

###  Ícono de la aplicación

<img width="280" alt="Ícono de la aplicación" src="https://github.com/user-attachments/assets/b91b6726-3f44-4a51-8abc-d896b7591414" />

</td>

<td align="center" width="50%">

<img width="500" alt="Paleta de colores" src="https://github.com/user-attachments/assets/28f56a29-fc3e-42d4-8f3c-3f5a11b1dc5d" />

</td>
</tr>
</table>

---

###  Pantallas de presentación (Splash)

<img width="260" alt="Pantalla Splash" src="https://github.com/user-attachments/assets/b001b282-7d89-46d6-9d70-8412568998fd" />

---

###  Login e ingreso rápido

<img width="260" alt="Login e ingreso rápido" src="https://github.com/user-attachments/assets/b6e2cdc9-6d91-49a4-8c14-e79be321c404" />

---

###  pantalla - Agregar empleado

<img width="260" alt="Agregar empleado" src="https://github.com/user-attachments/assets/8ca0bac5-8b94-43c6-9ddf-3a52fc541a6b" />

---

### pantallas - Agregar plato / carta de platos

<img width="260" alt="Agregar plato" src="https://github.com/user-attachments/assets/039cf26c-6c9f-4367-a0e1-1f149549d5d5"  />
<img width="260" alt="carta de platos" src="https://github.com/user-attachments/assets/bb12c13e-b99c-48fb-b62a-3d9cc0d0f809" />

---

### pantallas - Agregar bebida / carta de bebidas

<img width="260" alt="Agregar bebida" src="https://github.com/user-attachments/assets/ec6a90a2-5a39-4434-9a5e-f3a57361a747" />
<img width="260" alt="carta de bebida" src="https://github.com/user-attachments/assets/11e64e7f-f464-4f14-beb6-c9d7e6a84188" />

---

### pantallas - Agregar mesa

<img width="260" alt="Agregar mesa" src="https://github.com/user-attachments/assets/10f89c90-19bc-493a-89aa-32af7df43be0" />
&nbsp;&nbsp;&nbsp;
<img width="260" alt="Listado de mesas" src="https://github.com/user-attachments/assets/a861ac04-1b7f-4ae2-93be-28f9f3e0e326" />

---

### 👥 Punto 5 - Registro de cliente

<!-- TODO: Agregar captura del registro de cliente -->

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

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

## Actualizaciones del README

| # | Encargado | Fecha | 
|---|---------------------|-----|
| 1 | Angelozzi Santiago | 2/9 | 
| 2 | Angelozzi Santiago | 3/9 | 
| 3 | Angelozzi Santiago | 4/9 | 
| 4 | Angelozzi Santiago | 12/9 | 
| 5 | Angelozzi Santiago | 12/9 | 
| 6 | Angelozzi Santiago | 25/9 |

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

### Puntos funcionales

| Punto | Módulo                   | Estado      | Asignado        | Fecha inicio | Fecha fin  | Branch                     |
| ----- | ------------------------ | ----------- | ------------------ | ------------ | ---------- | -------------------------- |
| 1     | Agregar un empleado      | ✅ Completo | Angelozzi Santiago | 5/9 | 12/9 | `punto-1-empleado` |
| 2     | Agregar un nuevo plato   | ✅ Completo | Gatto Catriel      | 5/9 | 12/9 | `test/pre-deploy`   |
| 3     | Agregar una nueva bebida | ✅ Completo | Gatto Catriel      | 5/9 | 12/9 | `test/pre-deploy`   |
| 4     | Agregar una nueva mesa   | ✅ Completo | Famozo Luca        | 5/9 | 12/9 | `feature/mesas`     |
| 5     | Crear un cliente registrado | ✅ Completo | Famozo Luca     | 5/9 | 12/9 | `feature/registro-cliente`  |
| 6     | Verificar ingreso del cliente registrado                      | ✅ Completo | Schmidt Tobias     | 12/9 | 19/9 | |
| 7     | El dueño o supervisor rechaza a un cliente                    | ✅ Completo | Schmidt Tobias     | 12/9 | 19/9 | |
| 8     | El dueño o supervisor acepta a un cliente registrado          | ✅ Completo | Schmidt Tobias     | 12/9 | 19/9 | |
| 9     | Ingresar al local cómo un cliente anónimo                     | ✅ Completo | Famozo Luca        | 12/9 | 19/9 | |
| 10    | El metre asigna una mesa a un cliente registrado              | ✅ Completo | Famozo Luca        | 12/9 | 19/9 | |
| 11    | QR Mesa: Ver menú (3 fotos) y Chat de consulta rápida al mozo | ✅ Completo | Gatto Catriel      | 19/9 | 25/9 | |
| 12    | Realizar pedido de comensales (Cálculo de tiempo y Total)     | ✅ Completo | Gatto Catriel      | 19/9 | 25/9 | |
| 13    | Rechazar pedido para modificación por el cliente              | ✅ Completo | Gatto Catriel      | 19/9 | 25/9 | |
| 14    | Confirmar pedido y derivar a sectores                         | ✅ Completo | Gatto Catriel      | 19/9 | 25/9 | |
| 15    | Juegos interactivos para descuentos (10%, 15%, 20%)           | ✅ Completo | Schmidt Tobias     | 18/10 | 20/10 | `feat/correcciones_sprint5_primer-parcial` |
| 16    | Sector Cocina: Recibe, visualiza y lista pedidos pendientes   | ✅ Completo | Gatto Catriel      | 19/9 | 25/9 | |
| 17    | Sector Bar: Recibe, visualiza y lista pedidos pendientes      | ✅ Completo | Gatto Catriel      | 19/9 | 25/9 | |
| 18    | Aviso de sectores a mozo de que pedido está listo             | ✅ Completo | Angelozzi Santiago | 18/10 | 20/10 | `feat/correcciones_sprint5_primer-parcial` |
| 19    | Mozo entrega pedido (Cliente confirma en App)                 | ✅ Completo | Angelozzi Santiago | 18/10 | 20/10 | `feat/correcciones_sprint5_primer-parcial` |
| 20    | Completar encuesta de satisfacción (una por estadía)          | ✅ Completo | Angelozzi Santiago | 18/10 | 20/10 | `feat/correcciones_sprint5_primer-parcial` |
| 21    | Pedir cuenta (QR Propina, Descuentos Juegos, Total)           | ✅ Completo | Famozo Luca        | 18/10 | 20/10 | `feat/correcciones_sprint5_primer-parcial` |
| 22    | Mozo confirma el pago y se libera la mesa                     | ✅ Completo | A definir          | 18/10 | 20/10 | `feat/correcciones_sprint5_primer-parcial` |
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

###  Pantallas de presentación (Splash estatico y dinamico)

<img width="260"  alt="image" src="https://github.com/user-attachments/assets/c4bd4112-ceae-4537-981a-13dafdf8b781" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/fae75fba-6eed-4478-bf39-e92802c17ce3" />

---

###  Pantallas - Login e ingreso rápido

<img width="260"  alt="image" src="https://github.com/user-attachments/assets/4460c08f-5db4-473c-9f3f-54e2997cc17c" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/fca89669-23d3-496c-ba3e-da513e60c860" />

---

###  Pantallas - dueño/supervisor

<img width="260"  alt="image" src="https://github.com/user-attachments/assets/ef2d64bd-04f3-428c-b814-0838486bdae1" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/1d42a116-66c8-4638-a7ac-19af59b0abca" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/6513bd2f-d0e0-41e2-bc09-67863015c172" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/ea2d8fcf-bd51-4e65-b5d6-7dda0ec2e013" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/8790f76f-d3be-492b-b60b-c769468f0cdc" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/0573b382-2a64-4218-8edb-e1b17a83b8e6" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/22f78b96-5e1d-4b76-99fc-5c39f784ef37" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/86ee4cef-2f0d-42df-8a76-2d54f2bf77a8" />

---

### Pantallas - Cliente

<img width="260"  alt="image" src="https://github.com/user-attachments/assets/69577ad6-c907-4c41-85d3-4da4a4f46ed1" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/8b308099-ea2a-4bc1-a885-1fd5e21b7fc4" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/c2c8b3bc-252f-4fd9-85f5-47023a85e96f" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/5c205be7-1821-4200-9e22-486475e17119" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/1f08e53a-fd9b-4e0d-b821-f2854a2fb809" />

---

### Pantallas - Cantinero

<img width="260"  alt="image" src="https://github.com/user-attachments/assets/89d5ba67-1ca2-4b8a-b562-1a9e7579637b" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/7ceafd84-d09c-45dd-9c8a-5126eb2a2746" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/587a56f4-487e-49e2-8e1a-e7f2f77be562" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/1bda987d-3056-4398-9350-8b9fa42d6f7b" />

---

### Pantallas - Cocinero 

<img width="260"  alt="image" src="https://github.com/user-attachments/assets/706e5d63-e75f-4a1b-b17c-3dfb88dd9dc2" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/176b6ec4-6c8f-4e47-841a-9e45beb6612e" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/5826d82e-38ac-4ae7-8e58-b6c0a3870c29" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/f574c467-e78e-4102-94f5-3d2eeaa03a92" />

---

### Pamtallas - Mozo

<img width="260"  alt="image" src="https://github.com/user-attachments/assets/7d97a88d-f8a0-4509-a52f-ca6fc6185efa" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/055f35c9-3d3a-4f7b-b2b6-2fc9b1efed98" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/5560f9f0-7f65-4834-be51-8cef99071231" />

---
### Pamtallas - Metre
<img width="260"  alt="image"  src="https://github.com/user-attachments/assets/863689f9-2598-4575-8936-1605337a6ef0" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/a93c37c0-9d0b-4488-b694-740077f57b71" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/dba2e84b-717a-4fa5-9026-3440d9339706" />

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

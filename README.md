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
| 7 | Angelozzi Santiago | 23/10 |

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
| 20    | Completar encuesta de satisfacción (una por estadía)          | ✅ Completo | Famozo Luca | 18/10 | 20/10 | `feat/correcciones_sprint5_primer-parcial` |
| 21    | Pedir cuenta (QR Propina, Descuentos Juegos, Total)           | ✅ Completo | Famozo Luca        | 18/10 | 20/10 | `feat/correcciones_sprint5_primer-parcial` |
| 22    | Mozo confirma el pago y se libera la mesa                     | ✅ Completo | Schmidt Tobias         | 18/10 | 20/10 | `feat/correcciones_sprint5_primer-parcial` |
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

###  Pantallas - Registro de cliente e ingreso como cliente anónimo 

<img width="260"  alt="image" src="https://github.com/user-attachments/assets/de5babe5-e813-45bf-a43e-df9cf09d6c90" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/bc6527e8-8789-4276-bce6-442161cf103b" />

---

###  Pantallas - dueño/supervisor

<img width="260"  alt="image" src="https://github.com/user-attachments/assets/ef2d64bd-04f3-428c-b814-0838486bdae1" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/1d42a116-66c8-4638-a7ac-19af59b0abca" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/05e53e6f-8f82-4138-8dff-2c178aeeef87" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/ea2d8fcf-bd51-4e65-b5d6-7dda0ec2e013" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/8790f76f-d3be-492b-b60b-c769468f0cdc" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/b742d3e1-5382-49c3-8216-79046681346f" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/1bb53ed2-4c6e-48be-a8aa-2f8a11cdcbb5" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/870f51a9-eb86-4bdc-b51b-8b958a6a3cf3" />

---

### Pantallas - Cliente

<img width="260"  alt="image" src="https://github.com/user-attachments/assets/69577ad6-c907-4c41-85d3-4da4a4f46ed1" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/e8c360f2-aed2-4f0f-a5a3-3d5e5951305b" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/c2c8b3bc-252f-4fd9-85f5-47023a85e96f" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/ff7eede8-18c7-4169-afbf-e4ba9f6fbac2" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/7aefaf0b-ecc3-40a5-a5c8-d2cc1c3bf6d3" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/2e531c66-aa4c-4029-9db3-8e9c500e6ef4" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/b4feb618-20dc-4b81-aa78-cb3b0ad383c3" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/218940dd-1d29-42ca-8218-04e3ca1b9163" />

---

### Pantallas -Juegos

<img width="260"  alt="image" src="https://github.com/user-attachments/assets/9c24b423-3736-4fdb-9465-1748be03ca8e" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/7063e904-c089-4cae-b339-d3d88d066148" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/b6970d27-93ac-4c03-99e5-37ab34201a6c" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/85dbcc73-5f63-4322-bf1f-39e4cd08ba00" />

---

### Pantallas - Encuestas/resultados

<img width="260"  alt="image" src="https://github.com/user-attachments/assets/9c7bcb97-75e8-47f7-8e40-c59c7fb8da62" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/80590788-4fad-4bfe-a643-f2fdbf89b806" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/71061d16-3ba2-495a-bc9d-20c153411f29" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/10a2510c-ae9c-4acd-a6a7-c6523c75742a" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/b0b60948-806b-47f9-9a2c-6be82d907e1a" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/10e2621c-4fb5-499c-a9dd-68de5c96c5f8" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/2c4bba36-e23a-4ac2-8a3f-34974c177c29" />

---

### Pantallas - Mi cuenta

<img width="260"  alt="image" src="https://github.com/user-attachments/assets/a65619c4-edbf-4768-a242-9b4eaa8fa9b4" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/68b74a8a-0149-42c1-808d-4a613eac60a6" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/b1aa2613-51ba-48c6-9df8-b5adc8bdfa87" />

---

### Pantallas - Cantinero

<img width="260"  alt="image" src="https://github.com/user-attachments/assets/89d5ba67-1ca2-4b8a-b562-1a9e7579637b" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/7ceafd84-d09c-45dd-9c8a-5126eb2a2746" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/0ee51591-26f4-4834-92b1-9400b9fa002e" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/1bda987d-3056-4398-9350-8b9fa42d6f7b" />

---

### Pantallas - Cocinero 

<img width="260"  alt="image" src="https://github.com/user-attachments/assets/706e5d63-e75f-4a1b-b17c-3dfb88dd9dc2" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/176b6ec4-6c8f-4e47-841a-9e45beb6612e" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/e7218256-acbb-4c75-8b63-3b40e6ac8591" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/f574c467-e78e-4102-94f5-3d2eeaa03a92" />

---

### Pamtallas - Mozo

<img width="260"  alt="image" src="https://github.com/user-attachments/assets/51a830fc-2bad-4b94-aa68-79d83b1ca810" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/49cfbaa3-c722-40e7-88ce-55c24c5e15a0" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/4eb84966-0332-44b2-aae5-453febf3c3fa" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/1581e1aa-c316-4956-85a9-943ef3fa6546" />

---
### Pamtallas - Metre
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/3e250a25-f4a7-48ec-8277-541c88ce759d" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/d1b4deb3-cf31-4f79-892d-824994e8a6b1" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/e52b6d36-f5bd-46b1-ad3a-27a73553b163" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/f8ba3c99-af44-4e45-8a40-cadc871189b4" />

---
### Mails
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/7a96bdf3-88c0-4470-b0bd-5c77946c3d4b" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/28bd7266-92f5-4ee2-87fd-954ec793ff1c" />
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/0c0cd6fa-01a0-4e46-a8cf-1ade0897a1b7" />

---
### Ejemplo notificación 
<img width="260"  alt="image" src="https://github.com/user-attachments/assets/8728a4c9-52f2-48a8-b5b5-5bfeb3e2d82e" />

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

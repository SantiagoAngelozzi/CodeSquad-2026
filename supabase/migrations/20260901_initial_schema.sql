-- =============================================================
-- Esquema inicial de tablas - Sprint 1
-- Tablas: usuarios, perfiles, platos, bebidas, mesas, clientes_pendientes
-- =============================================================

-- TODO: Crear tabla de usuarios (auth se maneja con Supabase Auth)

-- TODO: Crear tabla de perfiles
-- Campos: id, user_id (FK auth.users), apellidos, nombres, dni, cuil, email, perfil, foto_url, estado
-- Perfiles posibles: 'dueno', 'supervisor', 'metre', 'mozo', 'cocinero', 'cantinero', 'cliente_registrado', 'cliente_anonimo'

-- TODO: Crear tabla de platos
-- Campos: id, nombre, descripcion, tiempo_elaboracion_min, precio, foto1_url, foto2_url, foto3_url, created_at

-- TODO: Crear tabla de bebidas
-- Campos: id, nombre, descripcion, tiempo_elaboracion_min, precio, foto1_url, foto2_url, foto3_url, created_at

-- TODO: Crear tabla de mesas
-- Campos: id, numero, cantidad_comensales, tipo ('VIP', 'estandar', 'reducida'), disponibilidad ('vacia', 'ocupada'), foto_url, qr_code_url, created_at

-- TODO: Crear tabla de clientes_pendientes
-- Campos: id, user_id, apellidos, nombres, dni, email, foto_url, estado ('pendiente_aprobacion', 'aprobado', 'rechazado'), created_at

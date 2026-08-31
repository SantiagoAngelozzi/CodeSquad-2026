-- =============================================================
-- Políticas de seguridad (RLS) por rol - Sprint 1
-- Roles: dueño, supervisor, mozo, cocinero, cantinero, cliente
-- =============================================================

-- TODO: Habilitar RLS en todas las tablas
-- ALTER TABLE perfiles ENABLE ROW LEVEL SECURITY;
-- ALTER TABLE platos ENABLE ROW LEVEL SECURITY;
-- ALTER TABLE bebidas ENABLE ROW LEVEL SECURITY;
-- ALTER TABLE mesas ENABLE ROW LEVEL SECURITY;
-- ALTER TABLE clientes_pendientes ENABLE ROW LEVEL SECURITY;

-- TODO: Políticas para perfiles
-- Dueño/Supervisor: CRUD completo
-- Empleados: solo lectura de su propio perfil

-- TODO: Políticas para platos
-- Cocinero: INSERT, UPDATE
-- Resto: SELECT

-- TODO: Políticas para bebidas
-- Cantinero: INSERT, UPDATE
-- Resto: SELECT

-- TODO: Políticas para mesas
-- Dueño/Supervisor: CRUD completo
-- Mozo/Metre: SELECT, UPDATE disponibilidad
-- Cliente: SELECT

-- TODO: Políticas para clientes_pendientes
-- Dueño/Supervisor: SELECT, UPDATE estado
-- Cliente: INSERT (solo su propio registro)

-- ============================================================
-- FIX DE PERMISOS Y CARACTERES: SPRINT 2 - TFI CodeSquad
-- Ejecutar en: Supabase Dashboard → SQL Editor → New query
-- ============================================================

-- 1. GRANTS para el rol anon (necesario en modo prototipo)
GRANT SELECT, INSERT, UPDATE, DELETE ON public.perfiles TO anon;
GRANT SELECT, INSERT, UPDATE, DELETE ON public.mesas TO anon;

-- 2. POLICIES para inserción y actualización en perfiles y mesas
DROP POLICY IF EXISTS "perfiles_insert_anon_sprint2" ON public.perfiles;
CREATE POLICY "perfiles_insert_anon_sprint2"
    ON public.perfiles FOR INSERT
    TO anon
    WITH CHECK (true);

DROP POLICY IF EXISTS "perfiles_update_anon_sprint2" ON public.perfiles;
CREATE POLICY "perfiles_update_anon_sprint2"
    ON public.perfiles FOR UPDATE
    TO anon
    USING (true);

DROP POLICY IF EXISTS "mesas_insert_anon_sprint2" ON public.mesas;
CREATE POLICY "mesas_insert_anon_sprint2"
    ON public.mesas FOR INSERT
    TO anon
    WITH CHECK (true);

DROP POLICY IF EXISTS "mesas_update_anon_sprint2" ON public.mesas;
CREATE POLICY "mesas_update_anon_sprint2"
    ON public.mesas FOR UPDATE
    TO anon
    USING (true);

-- 3. Corrección de codificación de caracteres en registros existentes
UPDATE public.perfiles 
SET apellidos = 'Dueño' 
WHERE email = 'dueno@codesquad.com' OR apellidos LIKE 'Due%';

UPDATE public.perfiles 
SET nombres = 'Nicolás' 
WHERE email = 'metre@codesquad.com' OR nombres LIKE 'Nicol%';

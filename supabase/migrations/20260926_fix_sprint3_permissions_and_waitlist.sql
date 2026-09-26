-- =============================================================
-- FIX DEFINITIVO DE PERMISOS SPRINT 3 - TFI CodeSquad
-- Ejecutar en: Supabase Dashboard → SQL Editor → New query → Run
-- =============================================================

-- 1. TABLA: lista_espera
CREATE TABLE IF NOT EXISTS public.lista_espera (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nombre TEXT NOT NULL,
    foto_url TEXT,
    es_anonimo BOOLEAN NOT NULL DEFAULT true,
    perfil_id UUID REFERENCES public.perfiles(id) ON DELETE SET NULL,
    estado TEXT NOT NULL DEFAULT 'esperando' CHECK (estado IN ('esperando', 'asignada', 'atendida', 'cancelada')),
    mesa_id UUID REFERENCES public.mesas(id) ON DELETE SET NULL,
    creado_en TIMESTAMPTZ DEFAULT timezone('utc'::text, now())
);

ALTER TABLE public.lista_espera ALTER COLUMN creado_en DROP NOT NULL;
ALTER TABLE public.lista_espera ALTER COLUMN creado_en SET DEFAULT timezone('utc'::text, now());

-- 2. TABLA: pedidos
CREATE TABLE IF NOT EXISTS public.pedidos (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    mesa_id UUID NOT NULL REFERENCES public.mesas(id) ON DELETE CASCADE,
    numero_mesa INT NOT NULL,
    cliente_id UUID REFERENCES public.perfiles(id) ON DELETE SET NULL,
    nombre_cliente TEXT NOT NULL,
    estado TEXT NOT NULL DEFAULT 'pendiente' CHECK (estado IN ('pendiente', 'confirmado', 'en_preparacion', 'listo', 'entregado', 'rechazado', 'modificado')),
    total NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    tiempo_estimado_min INT NOT NULL DEFAULT 0,
    motivo_rechazo TEXT,
    creado_en TIMESTAMPTZ DEFAULT timezone('utc'::text, now())
);

ALTER TABLE public.pedidos ALTER COLUMN creado_en DROP NOT NULL;
ALTER TABLE public.pedidos ALTER COLUMN creado_en SET DEFAULT timezone('utc'::text, now());

-- 3. TABLA: pedido_items
CREATE TABLE IF NOT EXISTS public.pedido_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    pedido_id UUID NOT NULL REFERENCES public.pedidos(id) ON DELETE CASCADE,
    producto_id TEXT NOT NULL,
    tipo_producto TEXT NOT NULL CHECK (tipo_producto IN ('plato', 'bebida')),
    nombre TEXT NOT NULL,
    precio_unitario NUMERIC(10, 2) NOT NULL,
    cantidad INT NOT NULL DEFAULT 1 CHECK (cantidad > 0),
    subtotal NUMERIC(10, 2) NOT NULL
);

-- 4. TABLA: mensajes_chat
CREATE TABLE IF NOT EXISTS public.mensajes_chat (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    mesa_id UUID NOT NULL REFERENCES public.mesas(id) ON DELETE CASCADE,
    remitente_id TEXT NOT NULL,
    remitente_nombre TEXT NOT NULL,
    remitente_rol TEXT NOT NULL,
    mensaje TEXT NOT NULL,
    creado_en TIMESTAMPTZ DEFAULT timezone('utc'::text, now())
);

ALTER TABLE public.mensajes_chat ALTER COLUMN creado_en DROP NOT NULL;
ALTER TABLE public.mensajes_chat ALTER COLUMN creado_en SET DEFAULT timezone('utc'::text, now());

-- 5. ÍNDICES
CREATE INDEX IF NOT EXISTS idx_lista_espera_estado ON public.lista_espera(estado);
CREATE INDEX IF NOT EXISTS idx_pedidos_mesa ON public.pedidos(mesa_id);
CREATE INDEX IF NOT EXISTS idx_pedidos_estado ON public.pedidos(estado);
CREATE INDEX IF NOT EXISTS idx_pedido_items_pedido ON public.pedido_items(pedido_id);
CREATE INDEX IF NOT EXISTS idx_mensajes_chat_mesa ON public.mensajes_chat(mesa_id, creado_en);

-- 6. HABILITAR ROW LEVEL SECURITY (RLS)
ALTER TABLE public.lista_espera ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.pedidos ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.pedido_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.mensajes_chat ENABLE ROW LEVEL SECURITY;

-- 7. POLÍTICAS RLS PERMISIVAS (Permite lectura y escritura tanto para anon como authenticated)
DROP POLICY IF EXISTS "Permitir todo en lista_espera" ON public.lista_espera;
CREATE POLICY "Permitir todo en lista_espera" ON public.lista_espera
    FOR ALL TO public USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "Permitir todo en pedidos" ON public.pedidos;
CREATE POLICY "Permitir todo en pedidos" ON public.pedidos
    FOR ALL TO public USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "Permitir todo en pedido_items" ON public.pedido_items;
CREATE POLICY "Permitir todo en pedido_items" ON public.pedido_items
    FOR ALL TO public USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "Permitir todo en mensajes_chat" ON public.mensajes_chat;
CREATE POLICY "Permitir todo en mensajes_chat" ON public.mensajes_chat
    FOR ALL TO public USING (true) WITH CHECK (true);

-- 8. PERMISOS EXPLÍCITOS (GRANT) PARA EL ROL anon (EL QUE USA LA APP) Y authenticated
GRANT ALL ON TABLE public.lista_espera TO anon, authenticated, service_role;
GRANT ALL ON TABLE public.pedidos TO anon, authenticated, service_role;
GRANT ALL ON TABLE public.pedido_items TO anon, authenticated, service_role;
GRANT ALL ON TABLE public.mensajes_chat TO anon, authenticated, service_role;

GRANT ALL ON ALL SEQUENCES IN SCHEMA public TO anon, authenticated, service_role;

-- 9. CONFIGURACIÓN DE STORAGE PARA SUBIDA DE FOTOS (productos_fotos)
INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES (
    'productos_fotos',
    'productos_fotos',
    true,
    52428800,
    ARRAY['image/jpeg', 'image/png', 'image/webp', 'image/jpg']
)
ON CONFLICT (id) DO UPDATE SET public = true;

ALTER TABLE storage.objects ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Permitir subida publica productos_fotos" ON storage.objects;
CREATE POLICY "Permitir subida publica productos_fotos" ON storage.objects
    FOR INSERT TO public
    WITH CHECK (bucket_id = 'productos_fotos');

DROP POLICY IF EXISTS "Permitir lectura publica productos_fotos" ON storage.objects;
CREATE POLICY "Permitir lectura publica productos_fotos" ON storage.objects
    FOR SELECT TO public
    USING (bucket_id = 'productos_fotos');

DROP POLICY IF EXISTS "Permitir update publico productos_fotos" ON storage.objects;
CREATE POLICY "Permitir update publico productos_fotos" ON storage.objects
    FOR UPDATE TO public
    USING (bucket_id = 'productos_fotos');

DROP POLICY IF EXISTS "Permitir delete publico productos_fotos" ON storage.objects;
CREATE POLICY "Permitir delete publico productos_fotos" ON storage.objects
    FOR DELETE TO public
    USING (bucket_id = 'productos_fotos');


ALTER TABLE public.pedidos DROP CONSTRAINT IF EXISTS pedidos_estado_check;
ALTER TABLE public.pedidos ADD CONSTRAINT pedidos_estado_check CHECK (estado IN ('pendiente', 'confirmado', 'en_preparacion', 'listo', 'entregado', 'rechazado', 'modificado', 'cancelado'));

ALTER TABLE public.pedidos ADD COLUMN IF NOT EXISTS estado_cocina TEXT NOT NULL DEFAULT 'no_aplica';
ALTER TABLE public.pedidos ADD COLUMN IF NOT EXISTS estado_bar TEXT NOT NULL DEFAULT 'no_aplica';
ALTER TABLE public.pedidos ADD COLUMN IF NOT EXISTS recepcion_confirmada BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE public.pedidos ADD COLUMN IF NOT EXISTS lista_espera_id UUID REFERENCES public.lista_espera(id) ON DELETE SET NULL;

ALTER TABLE public.pedidos DROP CONSTRAINT IF EXISTS pedidos_estado_cocina_check;
ALTER TABLE public.pedidos ADD CONSTRAINT pedidos_estado_cocina_check CHECK (estado_cocina IN ('no_aplica', 'pendiente', 'en_preparacion', 'listo'));
ALTER TABLE public.pedidos DROP CONSTRAINT IF EXISTS pedidos_estado_bar_check;
ALTER TABLE public.pedidos ADD CONSTRAINT pedidos_estado_bar_check CHECK (estado_bar IN ('no_aplica', 'pendiente', 'en_preparacion', 'listo'));

UPDATE public.pedidos p
SET estado_cocina = CASE
        WHEN NOT EXISTS (SELECT 1 FROM public.pedido_items i WHERE i.pedido_id = p.id AND i.tipo_producto = 'plato') THEN 'no_aplica'
        WHEN p.estado IN ('listo', 'entregado') THEN 'listo'
        WHEN p.estado = 'en_preparacion' THEN 'en_preparacion'
        ELSE 'pendiente'
    END,
    estado_bar = CASE
        WHEN NOT EXISTS (SELECT 1 FROM public.pedido_items i WHERE i.pedido_id = p.id AND i.tipo_producto = 'bebida') THEN 'no_aplica'
        WHEN p.estado IN ('listo', 'entregado') THEN 'listo'
        WHEN p.estado = 'en_preparacion' THEN 'en_preparacion'
        ELSE 'pendiente'
    END,
    recepcion_confirmada = (p.estado = 'entregado');

CREATE INDEX IF NOT EXISTS idx_pedidos_lista_espera ON public.pedidos(lista_espera_id);

CREATE TABLE IF NOT EXISTS public.juegos_intentos (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    lista_espera_id UUID REFERENCES public.lista_espera(id) ON DELETE CASCADE,
    perfil_id UUID REFERENCES public.perfiles(id) ON DELETE SET NULL,
    juego TEXT NOT NULL,
    gano BOOLEAN NOT NULL DEFAULT false,
    porcentaje INT NOT NULL DEFAULT 0 CHECK (porcentaje IN (0, 10, 15, 20)),
    creado_en TIMESTAMPTZ NOT NULL DEFAULT timezone('utc'::text, now())
);

CREATE INDEX IF NOT EXISTS idx_juegos_intentos_estadia ON public.juegos_intentos(lista_espera_id);

CREATE TABLE IF NOT EXISTS public.encuestas (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    lista_espera_id UUID UNIQUE REFERENCES public.lista_espera(id) ON DELETE SET NULL,
    perfil_id UUID REFERENCES public.perfiles(id) ON DELETE SET NULL,
    nombre_cliente TEXT NOT NULL,
    satisfaccion_general INT NOT NULL CHECK (satisfaccion_general BETWEEN 1 AND 5),
    calidad_comida INT NOT NULL CHECK (calidad_comida BETWEEN 1 AND 5),
    atencion_mozo INT NOT NULL CHECK (atencion_mozo BETWEEN 1 AND 5),
    rapidez TEXT NOT NULL CHECK (rapidez IN ('muy_rapido', 'adecuado', 'lento')),
    volveria BOOLEAN NOT NULL DEFAULT true,
    aspectos_destacados TEXT[] NOT NULL DEFAULT '{}',
    comentario TEXT,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT timezone('utc'::text, now())
);

CREATE INDEX IF NOT EXISTS idx_encuestas_creado_en ON public.encuestas(creado_en);

CREATE TABLE IF NOT EXISTS public.cuentas (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    lista_espera_id UUID UNIQUE REFERENCES public.lista_espera(id) ON DELETE SET NULL,
    mesa_id UUID NOT NULL REFERENCES public.mesas(id) ON DELETE CASCADE,
    numero_mesa INT NOT NULL,
    cliente_id UUID REFERENCES public.perfiles(id) ON DELETE SET NULL,
    nombre_cliente TEXT NOT NULL,
    subtotal NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    descuento_juego TEXT,
    descuento_porcentaje INT NOT NULL DEFAULT 0 CHECK (descuento_porcentaje IN (0, 10, 15, 20)),
    descuento_monto NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    propina_porcentaje INT CHECK (propina_porcentaje IN (0, 5, 10, 15, 20)),
    propina_monto NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    total NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    estado TEXT NOT NULL DEFAULT 'solicitada' CHECK (estado IN ('solicitada', 'pagada_pendiente', 'confirmada')),
    mozo_id UUID REFERENCES public.perfiles(id) ON DELETE SET NULL,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT timezone('utc'::text, now()),
    pagada_en TIMESTAMPTZ,
    confirmada_en TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_cuentas_estado ON public.cuentas(estado);
CREATE INDEX IF NOT EXISTS idx_cuentas_mesa ON public.cuentas(mesa_id);

CREATE OR REPLACE FUNCTION public.validar_confirmacion_cuenta()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF NEW.estado = 'confirmada' AND (TG_OP = 'INSERT' OR OLD.estado IS DISTINCT FROM 'confirmada') THEN
        IF EXISTS (
            SELECT 1
            FROM public.pedidos p
            WHERE p.estado NOT IN ('entregado', 'rechazado', 'cancelado')
              AND (
                  (NEW.lista_espera_id IS NOT NULL AND p.lista_espera_id = NEW.lista_espera_id)
                  OR (p.lista_espera_id IS NULL AND p.mesa_id = NEW.mesa_id)
              )
        ) THEN
            RAISE EXCEPTION 'No se puede confirmar el pago: la mesa % tiene pedidos sin entregar.', NEW.numero_mesa;
        END IF;
        NEW.confirmada_en := COALESCE(NEW.confirmada_en, timezone('utc'::text, now()));
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_validar_confirmacion_cuenta ON public.cuentas;
CREATE TRIGGER trg_validar_confirmacion_cuenta
BEFORE INSERT OR UPDATE ON public.cuentas
FOR EACH ROW EXECUTE FUNCTION public.validar_confirmacion_cuenta();

ALTER TABLE public.juegos_intentos ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.encuestas ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.cuentas ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Permitir todo en juegos_intentos" ON public.juegos_intentos;
CREATE POLICY "Permitir todo en juegos_intentos" ON public.juegos_intentos
    FOR ALL USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "Permitir todo en encuestas" ON public.encuestas;
CREATE POLICY "Permitir todo en encuestas" ON public.encuestas
    FOR ALL USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "Permitir todo en cuentas" ON public.cuentas;
CREATE POLICY "Permitir todo en cuentas" ON public.cuentas
    FOR ALL USING (true) WITH CHECK (true);

GRANT ALL ON TABLE public.juegos_intentos TO anon, authenticated, service_role;
GRANT ALL ON TABLE public.encuestas TO anon, authenticated, service_role;
GRANT ALL ON TABLE public.cuentas TO anon, authenticated, service_role;

INSERT INTO public.encuestas (
    nombre_cliente, satisfaccion_general, calidad_comida, atencion_mozo,
    rapidez, volveria, aspectos_destacados, comentario, creado_en
)
SELECT
    (ARRAY['Lucía Fernández', 'Martín Gómez', 'Sofía Ramírez', 'Julián Herrera', 'Valentina Ríos', 'Tomás Acosta', 'Camila Benítez', 'Nicolás Paz'])[1 + (g % 8)],
    s.satisfaccion,
    LEAST(5, GREATEST(1, s.satisfaccion + ((g % 3) - 1))),
    GREATEST(1, s.satisfaccion - (g % 2)),
    (ARRAY['muy_rapido', 'adecuado', 'adecuado', 'lento'])[1 + (g % 4)],
    s.satisfaccion >= 3,
    CASE g % 4
        WHEN 0 THEN ARRAY['comida', 'ambiente']
        WHEN 1 THEN ARRAY['atencion']
        WHEN 2 THEN ARRAY['precio', 'comida']
        ELSE ARRAY['ambiente']
    END,
    (ARRAY['Todo muy rico.', 'Volveremos pronto.', 'La atención fue excelente.', 'Podría mejorar la espera.', NULL])[1 + (g % 5)],
    timezone('utc'::text, now()) - ((g * 9) || ' hours')::interval - ((g % 7) || ' minutes')::interval
FROM generate_series(1, 74) AS g
CROSS JOIN LATERAL (
    SELECT CASE
        WHEN g % 20 < 10 THEN 5
        WHEN g % 20 < 15 THEN 4
        WHEN g % 20 < 18 THEN 3
        WHEN g % 20 < 19 THEN 2
        ELSE 1
    END AS satisfaccion
) AS s;

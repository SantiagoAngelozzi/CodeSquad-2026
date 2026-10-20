CREATE OR REPLACE FUNCTION public.derivar_estado_pedido()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    activos TEXT[];
BEGIN
    IF NEW.estado NOT IN ('confirmado', 'en_preparacion', 'listo') THEN
        RETURN NEW;
    END IF;

    activos := ARRAY(
        SELECT s FROM unnest(ARRAY[NEW.estado_cocina, NEW.estado_bar]) AS s
        WHERE s <> 'no_aplica'
    );

    IF cardinality(activos) = 0 THEN
        RETURN NEW;
    ELSIF 'listo' = ALL(activos) THEN
        NEW.estado := 'listo';
    ELSIF 'en_preparacion' = ANY(activos) OR 'listo' = ANY(activos) THEN
        NEW.estado := 'en_preparacion';
    ELSE
        NEW.estado := 'confirmado';
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_derivar_estado_pedido ON public.pedidos;
CREATE TRIGGER trg_derivar_estado_pedido
BEFORE UPDATE OF estado, estado_cocina, estado_bar ON public.pedidos
FOR EACH ROW EXECUTE FUNCTION public.derivar_estado_pedido();

UPDATE public.pedidos
SET estado_cocina = estado_cocina
WHERE estado IN ('confirmado', 'en_preparacion', 'listo');

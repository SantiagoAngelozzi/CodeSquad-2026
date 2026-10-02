-- ==============================================================================
-- RESET Y CARGA LIMPIA DE CARTA: PLATOS, BEBIDAS Y POSTRES - SABORES RESTAURANTE
-- ==============================================================================
-- Ejecutar en: Supabase Dashboard → SQL Editor → New query → Run
-- Proyecto: CodeSquad TFI 2026 - Sabores Restaurante
-- ==============================================================================

-- ------------------------------------------------------------------------------
-- 1. HABILITACIÓN DE PERMISOS Y POLÍTICAS RLS (Anon + Authenticated + ServiceRole)
-- ------------------------------------------------------------------------------
ALTER TABLE public.platos ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.bebidas ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Permitir todo en platos" ON public.platos;
CREATE POLICY "Permitir todo en platos" ON public.platos
    FOR ALL TO public USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "Permitir todo en bebidas" ON public.bebidas;
CREATE POLICY "Permitir todo en bebidas" ON public.bebidas
    FOR ALL TO public USING (true) WITH CHECK (true);

GRANT ALL ON TABLE public.platos TO anon, authenticated, service_role;
GRANT ALL ON TABLE public.bebidas TO anon, authenticated, service_role;

-- ------------------------------------------------------------------------------
-- 2. LIMPIEZA DE DATOS EXISTENTES
-- ------------------------------------------------------------------------------
DELETE FROM public.platos;
DELETE FROM public.bebidas;

-- ------------------------------------------------------------------------------
-- 3. INSERCIÓN DE 10 PLATOS PRINCIPALES (COMIDAS SALADAS)
-- ------------------------------------------------------------------------------
INSERT INTO public.platos (
    id, nombre, descripcion, tiempo_elaboracion_min, precio, foto1_url, foto2_url, foto3_url, activo, creado_en
) VALUES
(
    'a1000000-0000-0000-0000-000000000001',
    'Bife de Chorizo a las Brasas',
    'Bife de chorizo de 400g madurado a la leña, servido con papas rústicas al romero y manteca emulsionada de chimichurri casero.',
    25,
    16500.00,
    'https://images.unsplash.com/photo-1558030006-450675393462?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1544025162-d76694265947?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1504674900247-0877df9cc836?w=800&auto=format&fit=crop&q=80',
    true,
    now()
),
(
    'a1000000-0000-0000-0000-000000000002',
    'Milanesa Napolitana de Lomo',
    'Milanesa de lomo empanada con crocante dorado, salsa de tomate artesanal, jamón cocido natural y abundante mozzarella gratinada con papas fritas bastón.',
    20,
    14800.00,
    'https://images.unsplash.com/photo-1599974579688-8dbdd335c77f?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1555939594-58d7cb561ad1?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1546069901-ba9599a7e63c?w=800&auto=format&fit=crop&q=80',
    true,
    now()
),
(
    'a1000000-0000-0000-0000-000000000003',
    'Ojo de Bife con Vegetales Asados',
    'Corte premium a la parrilla servido a punto con emulsión de chimichurri, morrones, cebollas moradas y calabazas asadas de estación.',
    25,
    18200.00,
    'https://images.unsplash.com/photo-1558030006-450675393462?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1544025162-d76694265947?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1504674900247-0877df9cc836?w=800&auto=format&fit=crop&q=80',
    true,
    now()
),
(
    'a1000000-0000-0000-0000-000000000004',
    'Salmón Rosado con Puré Especiado',
    'Filet fresco de salmón rosado sellado a la manteca negra sobre puré suave de calabaza al curry y espárragos verdes grillados.',
    22,
    19500.00,
    'https://images.unsplash.com/photo-1467003909585-2f8a72700288?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1519708227418-c8fd9a32b7a2?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1498837167922-ddd27525d352?w=800&auto=format&fit=crop&q=80',
    true,
    now()
),
(
    'a1000000-0000-0000-0000-000000000005',
    'Ravioles Caseros de Ricota y Nuez',
    'Pasta rellena artesanal elaborada en el día con ricota cremosa y nueces pecán, con salsa pomodoro rústica y escamas de queso sardo estacionado.',
    18,
    11500.00,
    'https://images.unsplash.com/photo-1551183053-bf91a1d81141?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1621996346565-e3d5d62810a9?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?w=800&auto=format&fit=crop&q=80',
    true,
    now()
),
(
    'a1000000-0000-0000-0000-000000000006',
    'Sorrentinos de Jamón y Mozzarella',
    'Sorrentinos artesanales cocidos al dente con suave crema de finas hierbas y variedad de hongos de pino y portobellos salteados.',
    18,
    12200.00,
    'https://images.unsplash.com/photo-1551183053-bf91a1d81141?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1621996346565-e3d5d62810a9?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?w=800&auto=format&fit=crop&q=80',
    true,
    now()
),
(
    'a1000000-0000-0000-0000-000000000007',
    'Hamburguesa Gourmet Sabores',
    'Medallón de carne 100% roast beef de 200g, queso cheddar inglés derretido, panceta ahumada crujiente, cebolla morada y salsa de la casa en pan brioche.',
    16,
    12900.00,
    'https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1586190848861-99aa4a171e90?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1550547660-d9450f859349?w=800&auto=format&fit=crop&q=80',
    true,
    now()
),
(
    'a1000000-0000-0000-0000-000000000008',
    'Pizza Margherita Tradicional',
    'Pizza estilo napolitano a la piedra con fermentación de 48hs, salsa de tomates San Marzano frescos, fior di latte, hojas de albahaca y aceite de oliva virgen extra.',
    15,
    10500.00,
    'https://images.unsplash.com/photo-1513104890138-7c749659a591?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1565299624946-b28f40a0ae38?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1574071318508-1cdbab80d002?w=800&auto=format&fit=crop&q=80',
    true,
    now()
),
(
    'a1000000-0000-0000-0000-000000000009',
    'Empanadas Criollas al Horno de Barro (Trío)',
    'Tres empanadas de carne cortada a cuchillo suavemente especiada con cebolla de verdeo, pimentón dulce y huevo duro en masa casera crocante.',
    14,
    6800.00,
    'https://images.unsplash.com/photo-1628840042765-356cda07504e?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1608897013039-887f21d8c804?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1541592106381-b31e9677c0e5?w=800&auto=format&fit=crop&q=80',
    true,
    now()
),
(
    'a1000000-0000-0000-0000-000000000010',
    'Ensalada César con Pollo a las Brasas',
    'Mix de lechugas frescas crujientes, pechuga de pollo grillada en tiras, croutons dorados, escamas de queso sardo y aderezo césar clásico.',
    12,
    9800.00,
    'https://images.unsplash.com/photo-1512621776951-a57141f2eefd?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1540420773420-3366772f4999?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1546069901-ba9599a7e63c?w=800&auto=format&fit=crop&q=80',
    true,
    now()
);

-- ------------------------------------------------------------------------------
-- 4. INSERCIÓN DE 5 POSTRES (En tabla platos con palabras clave detectadas por la App)
-- ------------------------------------------------------------------------------
INSERT INTO public.platos (
    id, nombre, descripcion, tiempo_elaboracion_min, precio, foto1_url, foto2_url, foto3_url, activo, creado_en
) VALUES
(
    'a2000000-0000-0000-0000-000000000001',
    'Volcán de Chocolate con Helado',
    'Postre tibio con centro fundido de puro chocolate belga semiamargo, acompañado con bocha de helado artesanal de crema americana.',
    15,
    5800.00,
    'https://images.unsplash.com/photo-1551024709-8f23befc6f87?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1578985545062-69928b1d9587?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1563729784474-d77dbb933a9e?w=800&auto=format&fit=crop&q=80',
    true,
    now()
),
(
    'a2000000-0000-0000-0000-000000000002',
    'Flan Casero Mixto',
    'Flan tradicional de huevos de campo con caramelo dorado, servido con dulce de leche repostero y crema chantilly fresca.',
    8,
    4500.00,
    'https://images.unsplash.com/photo-1551024709-8f23befc6f87?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1578985545062-69928b1d9587?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1563729784474-d77dbb933a9e?w=800&auto=format&fit=crop&q=80',
    true,
    now()
),
(
    'a2000000-0000-0000-0000-000000000003',
    'Chocotorta Tradicional Argentina',
    'Auténtica torta de galletitas Chocolinas humedecidas en café espresso con relleno cremoso de dulce de leche y queso crema.',
    5,
    4900.00,
    'https://images.unsplash.com/photo-1578985545062-69928b1d9587?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1551024709-8f23befc6f87?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1563729784474-d77dbb933a9e?w=800&auto=format&fit=crop&q=80',
    true,
    now()
),
(
    'a2000000-0000-0000-0000-000000000004',
    'Tiramisú Clásico al Café',
    'Postre italiano en capas de vainillas embebidas en licor de café y café tostado, crema de queso mascarpone y lluvia de cacao puro.',
    6,
    5200.00,
    'https://images.unsplash.com/photo-1578985545062-69928b1d9587?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1563729784474-d77dbb933a9e?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1551024709-8f23befc6f87?w=800&auto=format&fit=crop&q=80',
    true,
    now()
),
(
    'a2000000-0000-0000-0000-000000000005',
    'Cheesecake de Frutos Rojos',
    'Tarta horneada de crema de queso sobre base crocante de masa sablée de manteca, bañada con coulis casero de frutos rojos patagónicos.',
    8,
    5400.00,
    'https://images.unsplash.com/photo-1563729784474-d77dbb933a9e?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1551024709-8f23befc6f87?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1578985545062-69928b1d9587?w=800&auto=format&fit=crop&q=80',
    true,
    now()
);

-- ------------------------------------------------------------------------------
-- 5. INSERCIÓN DE 10 BEBIDAS
-- ------------------------------------------------------------------------------
INSERT INTO public.bebidas (
    id, nombre, descripcion, tiempo_elaboracion_min, precio, foto1_url, foto2_url, foto3_url, activo, creado_en
) VALUES
(
    'b1000000-0000-0000-0000-000000000001',
    'Copa de Vino Tinto Malbec Reserva',
    'Vino mendocino de alta gama con paso por barrica de roble francés, notas intensas de ciruela madura, mora y vainilla.',
    3,
    6500.00,
    'https://images.unsplash.com/photo-1510812431401-41d2bd2722f3?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1506377247377-2a5b3b417ebb?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1558001373-4b93452086ac?w=800&auto=format&fit=crop&q=80',
    true,
    now()
),
(
    'b1000000-0000-0000-0000-000000000002',
    'Copa de Vino Blanco Chardonnay',
    'Vino blanco fresco y elegante con aromas florales, durazno blanco y sutil toque cítrico mineral.',
    3,
    5800.00,
    'https://images.unsplash.com/photo-1510812431401-41d2bd2722f3?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1506377247377-2a5b3b417ebb?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1558001373-4b93452086ac?w=800&auto=format&fit=crop&q=80',
    true,
    now()
),
(
    'b1000000-0000-0000-0000-000000000003',
    'Cerveza Artesanal IPA (Pinta)',
    'Pinta de cerveza tirada artesanal, amargor medio-alto con marcado perfil aromático de lúpulos cítricos y frutas tropicales.',
    4,
    4200.00,
    'https://images.unsplash.com/photo-1608270119330-2228e9323ea5?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1535958636474-b021ee887b13?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1566633806327-68e152aaf26d?w=800&auto=format&fit=crop&q=80',
    true,
    now()
),
(
    'b1000000-0000-0000-0000-000000000004',
    'Cerveza Honey Golden Ale (Pinta)',
    'Pinta de cerveza rubia suave y refrescante, endulzada sutilmente en maduración con miel pura de pradera.',
    4,
    4000.00,
    'https://images.unsplash.com/photo-1608270119330-2228e9323ea5?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1535958636474-b021ee887b13?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1566633806327-68e152aaf26d?w=800&auto=format&fit=crop&q=80',
    true,
    now()
),
(
    'b1000000-0000-0000-0000-000000000005',
    'Gin Tonic con Frutos Rojos',
    'Gin premium destilado con botánicos patagónicos, agua tónica en lata, bayas de enebro y frutos rojos frescos de estación.',
    5,
    5900.00,
    'https://images.unsplash.com/photo-1514362545857-3bc16c4c7d1b?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1551024709-8f23befc6f87?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1527281400683-1aae777175f8?w=800&auto=format&fit=crop&q=80',
    true,
    now()
),
(
    'b1000000-0000-0000-0000-000000000006',
    'Fernet Tradicional con Cola',
    'Clásico trago argentino servido en vaso alto con proporción 70/30, fernet italiano, bebida cola y abundante hielo frappé.',
    3,
    4800.00,
    'https://images.unsplash.com/photo-1514362545857-3bc16c4c7d1b?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1527281400683-1aae777175f8?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1551024709-8f23befc6f87?w=800&auto=format&fit=crop&q=80',
    true,
    now()
),
(
    'b1000000-0000-0000-0000-000000000007',
    'Limonada con Menta y Jengibre',
    'Jarra individual de jugo natural de limones seleccionados, hojas de menta fresca del huerto y jengibre rallado.',
    4,
    3200.00,
    'https://images.unsplash.com/photo-1513558161293-cdaf765ed2fd?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1622483767028-3f66f32aef97?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1548839140-29a749e1bc4e?w=800&auto=format&fit=crop&q=80',
    true,
    now()
),
(
    'b1000000-0000-0000-0000-000000000008',
    'Jugo Exprimido de Naranja Natural',
    'Jugo 100% puro de naranjas valencianas recién exprimidas, servido fresco sin conservantes ni azúcar agregada.',
    3,
    3000.00,
    'https://images.unsplash.com/photo-1513558161293-cdaf765ed2fd?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1622483767028-3f66f32aef97?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1548839140-29a749e1bc4e?w=800&auto=format&fit=crop&q=80',
    true,
    now()
),
(
    'b1000000-0000-0000-0000-000000000009',
    'Gaseosa Coca Cola 350ml',
    'Botella de vidrio individual de 350ml, servida fría con vaso y rodaja de limón opcional.',
    1,
    2200.00,
    'https://images.unsplash.com/photo-1622483767028-3f66f32aef97?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1513558161293-cdaf765ed2fd?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1548839140-29a749e1bc4e?w=800&auto=format&fit=crop&q=80',
    true,
    now()
),
(
    'b1000000-0000-0000-0000-000000000010',
    'Agua Mineral de Manantial (500ml)',
    'Agua mineral pura de manantial, baja en sodio. Disponible con gas o sin gas a elección.',
    1,
    1800.00,
    'https://images.unsplash.com/photo-1548839140-29a749e1bc4e?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1513558161293-cdaf765ed2fd?w=800&auto=format&fit=crop&q=80',
    'https://images.unsplash.com/photo-1622483767028-3f66f32aef97?w=800&auto=format&fit=crop&q=80',
    true,
    now()
);

-- ------------------------------------------------------------------------------
-- 6. VERIFICACIÓN FINAL
-- ------------------------------------------------------------------------------
SELECT 
    'Platos (Comidas)' AS categoria, 
    COUNT(*) AS total 
FROM public.platos 
WHERE NOT (lower(nombre || ' ' || descripcion) ~* '(postre|torta|flan|helado|dulce|brownie|tiramisu|cheesecake|volcan|panqueque|chocotorta|budin)')
UNION ALL
SELECT 
    'Postres' AS categoria, 
    COUNT(*) AS total 
FROM public.platos 
WHERE (lower(nombre || ' ' || descripcion) ~* '(postre|torta|flan|helado|dulce|brownie|tiramisu|cheesecake|volcan|panqueque|chocotorta|budin)')
UNION ALL
SELECT 
    'Bebidas' AS categoria, 
    COUNT(*) AS total 
FROM public.bebidas;

-- ============================================================
-- PREPARACIÓN INICIAL - TFI CodeSquad 2026
-- ============================================================
-- Inserción o actualización de registros iniciales (Idempotente)
-- Incluye: Usuarios (Perfiles), Platos, Bebidas y Mesas.
-- Utiliza ON CONFLICT para evitar errores de clave duplicada y
-- respeta las restricciones de Foreign Key (estadias, consumos, etc.).

-- 1. Usuarios (Perfiles para ingreso rápido)
INSERT INTO public.perfiles (nombres, apellidos, dni, cuil, email, rol, estado, foto_url) VALUES
('Maximiliano', 'Dueño', '11111111', '20111111112', 'dueno@codesquad.com', 'dueno', 'aprobado', 'https://via.placeholder.com/150'),
('Alejandro', 'Supervisor', '22222222', '20222222222', 'supervisor@codesquad.com', 'supervisor', 'aprobado', 'https://via.placeholder.com/150'),
('Nicolás', 'Metre', '33333333', '20333333332', 'metre@codesquad.com', 'metre', 'aprobado', 'https://via.placeholder.com/150'),
('Augusto', 'Mozo', '44444444', '20444444442', 'mozo@codesquad.com', 'mozo', 'aprobado', 'https://via.placeholder.com/150'),
('Octavio', 'Cocinero', '55555555', '20555555552', 'cocinero@codesquad.com', 'cocinero', 'aprobado', 'https://via.placeholder.com/150'),
('Santiago', 'Cantinero', '66666666', '20666666662', 'cantinero@codesquad.com', 'cantinero', 'aprobado', 'https://via.placeholder.com/150'),
('Juan', 'Cliente', '77777777', '20777777772', 'cliente@codesquad.com', 'cliente_registrado', 'aprobado', 'https://via.placeholder.com/150')
ON CONFLICT (email) DO UPDATE SET
    nombres = EXCLUDED.nombres,
    apellidos = EXCLUDED.apellidos,
    dni = EXCLUDED.dni,
    cuil = EXCLUDED.cuil,
    rol = EXCLUDED.rol,
    estado = EXCLUDED.estado;

-- 2. Platos (5 registros mínimos)
INSERT INTO public.platos (nombre, descripcion, tiempo_elaboracion_min, precio, foto1_url, foto2_url, foto3_url) VALUES
('Milanesa a la Napolitana', 'Milanesa de ternera con salsa de tomate, jamón y muzzarella. Acompañada de papas fritas.', 25, 8500, 'https://via.placeholder.com/150', 'https://via.placeholder.com/150', 'https://via.placeholder.com/150'),
('Bife de Chorizo', 'Bife de chorizo de 400g a la parrilla con chimichurri y ensalada mixta.', 30, 12000, 'https://via.placeholder.com/150', 'https://via.placeholder.com/150', 'https://via.placeholder.com/150'),
('Ravioles de Verdura', 'Ravioles de verdura y ricota con salsa mixta y queso rallado.', 20, 7500, 'https://via.placeholder.com/150', 'https://via.placeholder.com/150', 'https://via.placeholder.com/150'),
('Pizza Margarita', 'Pizza de molde con salsa de tomate, muzzarella y albahaca fresca.', 15, 6000, 'https://via.placeholder.com/150', 'https://via.placeholder.com/150', 'https://via.placeholder.com/150'),
('Hamburguesa Completa', 'Hamburguesa casera con queso, jamón, lechuga, tomate y huevo frito. Con papas fritas.', 20, 8000, 'https://via.placeholder.com/150', 'https://via.placeholder.com/150', 'https://via.placeholder.com/150')
ON CONFLICT (nombre) DO UPDATE SET
    descripcion = EXCLUDED.descripcion,
    tiempo_elaboracion_min = EXCLUDED.tiempo_elaboracion_min,
    precio = EXCLUDED.precio;

-- 3. Bebidas (5 registros mínimos)
INSERT INTO public.bebidas (nombre, descripcion, tiempo_elaboracion_min, precio, foto1_url, foto2_url, foto3_url) VALUES
('Agua Sin Gas', 'Botella de agua mineral sin gas 500ml.', 1, 1500, 'https://via.placeholder.com/150', 'https://via.placeholder.com/150', 'https://via.placeholder.com/150'),
('Coca Cola', 'Lata de Coca Cola regular 354ml.', 1, 2000, 'https://via.placeholder.com/150', 'https://via.placeholder.com/150', 'https://via.placeholder.com/150'),
('Cerveza IPA', 'Pinta de cerveza artesanal estilo IPA.', 5, 3500, 'https://via.placeholder.com/150', 'https://via.placeholder.com/150', 'https://via.placeholder.com/150'),
('Vino Tinto Malbec', 'Botella de vino tinto Malbec 750ml.', 5, 8500, 'https://via.placeholder.com/150', 'https://via.placeholder.com/150', 'https://via.placeholder.com/150'),
('Limonada con Menta', 'Limonada casera con menta y jengibre.', 5, 2500, 'https://via.placeholder.com/150', 'https://via.placeholder.com/150', 'https://via.placeholder.com/150')
ON CONFLICT (nombre) DO UPDATE SET
    descripcion = EXCLUDED.descripcion,
    tiempo_elaboracion_min = EXCLUDED.tiempo_elaboracion_min,
    precio = EXCLUDED.precio;

-- 4. Mesas (5 registros mínimos)
INSERT INTO public.mesas (numero, cantidad_comensales, tipo, disponibilidad, codigo_qr) VALUES
(1, 2, 'estandar', 'libre', 'QR_MESA_1'),
(2, 4, 'estandar', 'libre', 'QR_MESA_2'),
(3, 6, 'vip', 'libre', 'QR_MESA_3'),
(4, 2, 'movilidad_reducida', 'libre', 'QR_MESA_4'),
(5, 8, 'estandar', 'libre', 'QR_MESA_5')
ON CONFLICT (numero) DO UPDATE SET
    cantidad_comensales = EXCLUDED.cantidad_comensales,
    tipo = EXCLUDED.tipo,
    codigo_qr = EXCLUDED.codigo_qr;

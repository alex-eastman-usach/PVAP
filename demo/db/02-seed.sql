-- Permite generar hashes BCrypt ($2a$10$...) compatibles con BCryptPasswordEncoder de Spring Security
CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- Usuarios demo (contraseña inicial: Demo1234 — cámbiala aquí si prefieres otra)
INSERT INTO usuario (nombre, rut, email, password, rol, activo, intentos_fallidos)
VALUES
    ('Cliente Demo',       '11.111.111-1', 'cliente@pvap.test',  crypt('Demo1234', gen_salt('bf', 10)), 'CLIENTE',       TRUE, 0),
    ('Segundo Cliente',    '22.222.222-2', 'cliente2@pvap.test', crypt('Demo1234', gen_salt('bf', 10)), 'CLIENTE',       TRUE, 0),
    ('Administrador Demo', '33.333.333-3', 'admin@pvap.test',    crypt('Demo1234', gen_salt('bf', 10)), 'ADMINISTRADOR', TRUE, 0)
ON CONFLICT DO NOTHING;

-- Categorías de material
INSERT INTO categoria_material (nombre)
VALUES
    ('Papel'),
    ('Cartón'),
    ('Plástico'),
    ('Aceite'),
    ('Químico')
ON CONFLICT DO NOTHING;

-- Servicios de reciclaje asociados a cada categoría
INSERT INTO servicio_reciclaje (nombre, descripcion, precio_base, unidad_medida, estado, categoria_id, cobertura, frecuencias_disponibles)
SELECT v.nombre, v.descripcion, v.precio_base, v.unidad_medida, 'ACTIVO', c.id,
       'Santiago|Estación Central|Maipú|Providencia|Ñuñoa', v.frecuencias
FROM (VALUES
    ('Papel',    'Recolección de papel',    'Retiro de papel en comunas de la Región Metropolitana.',    120.00,   'kg',     'UNICA|SEMANAL|MENSUAL'),
    ('Cartón',   'Recolección de cartón',   'Retiro de cartón en comunas de la Región Metropolitana.',   100.00,   'kg',     'UNICA|SEMANAL|MENSUAL'),
    ('Plástico', 'Recolección de plástico', 'Retiro de plástico en comunas de la Región Metropolitana.', 180.00,   'kg',     'UNICA|SEMANAL|MENSUAL'),
    ('Aceite',   'Recolección de aceite',   'Retiro de aceite en comunas de la Región Metropolitana.',   9000.00,  'retiro', 'UNICA|MENSUAL'),
    ('Químico',  'Recolección de químicos', 'Retiro de químico en comunas de la Región Metropolitana.',  15000.00, 'retiro', 'UNICA')
) AS v(material, nombre, descripcion, precio_base, unidad_medida, frecuencias)
JOIN categoria_material c ON LOWER(c.nombre) = LOWER(v.material)
ON CONFLICT (nombre) DO NOTHING;

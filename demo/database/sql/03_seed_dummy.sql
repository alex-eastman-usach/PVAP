-- Datos dummy para Contratación de servicios de reciclaje (CU_010/CU_011) y Gestionar facturación (RF_009)
-- Contraseña de todos los usuarios demo: Pvap2026
-- Ejecutar en la BD pvap_dev: psql -d pvap_dev -f 03_seed_dummy.sql

BEGIN;
-- No mezclar las referencias numéricas de esta muestra con cuentas ni contratos existentes.
DO $$
BEGIN
    IF EXISTS (SELECT FROM usuarios) OR EXISTS (SELECT FROM categorias_material)
       OR EXISTS (SELECT FROM formularios_recoleccion) THEN
        RAISE EXCEPTION 'La carga de ejemplo requiere una base de demostración vacía.';
    END IF;
END
$$;

-- 1. Usuarios (BCrypt para 'Pvap2026')
INSERT INTO usuarios (id, nombre, rut, email, password, rol, activo, intentos_fallidos, bloqueado_hasta)
VALUES
    (1, 'Cliente Demo', '11.111.111-1', 'cliente@pvap.test', '$2a$10$dzknMpAkeFHT1KZ9BOZLA.w3MAQWJaIXmOxC.n10VZnOuGHO9oAoi', 'CLIENTE', TRUE, 0, NULL),
    (2, 'Empresa PapelSur SpA', '22.222.222-2', 'cliente2@pvap.test', '$2a$10$dzknMpAkeFHT1KZ9BOZLA.w3MAQWJaIXmOxC.n10VZnOuGHO9oAoi', 'CLIENTE', TRUE, 0, NULL),
    (3, 'Administrador Demo', '33.333.333-3', 'admin@pvap.test', '$2a$10$dzknMpAkeFHT1KZ9BOZLA.w3MAQWJaIXmOxC.n10VZnOuGHO9oAoi', 'ADMINISTRADOR', TRUE, 0, NULL)
ON CONFLICT (id) DO NOTHING;

-- 2. Categorías de material
INSERT INTO categorias_material (id, nombre, descripcion)
VALUES
    (1, 'Papel', 'Residuos de papel de oficina, archivo y prensa.'),
    (2, 'Cartón', 'Cajas de cartón corrugado y embalajes limpios.'),
    (3, 'Plástico', 'Envases PET, HDPE y film industrial reciclable.'),
    (4, 'Aceite', 'Aceite vegetal o industrial en bidones sellados.'),
    (5, 'Químico', 'Residuos químicos sujetos a manejo especializado.')
ON CONFLICT (id) DO NOTHING;

-- 3. Servicios de reciclaje ofrecidos
INSERT INTO servicios_reciclaje (id, nombre, descripcion, precio_base, unidad_medida, estado, categoria_id, cobertura, frecuencias_disponibles)
VALUES
    (1, 'Recolección de papel', 'Retiro de papel en comunas de la Región Metropolitana.', 120.00, 'kg', 'ACTIVO', 1, 'Santiago|Estación Central|Maipú|Providencia|Ñuñoa', 'UNICA|SEMANAL|MENSUAL'),
    (2, 'Recolección de cartón', 'Retiro de cartón en comunas de la Región Metropolitana.', 100.00, 'kg', 'ACTIVO', 2, 'Santiago|Estación Central|Maipú|Providencia|Ñuñoa', 'UNICA|SEMANAL|MENSUAL'),
    (3, 'Recolección de plástico', 'Retiro de plástico en comunas de la Región Metropolitana.', 180.00, 'kg', 'ACTIVO', 3, 'Santiago|Estación Central|Maipú|Providencia|Ñuñoa', 'UNICA|SEMANAL|MENSUAL'),
    (4, 'Recolección de aceite', 'Retiro de aceite en comunas de la Región Metropolitana.', 9000.00, 'retiro', 'ACTIVO', 4, 'Santiago|Estación Central|Maipú|Providencia|Ñuñoa', 'UNICA|MENSUAL'),
    (5, 'Recolección de químicos', 'Retiro de químicos en comunas de la Región Metropolitana.', 15000.00, 'retiro', 'ACTIVO', 5, 'Santiago|Estación Central|Maipú|Providencia|Ñuñoa', 'UNICA')
ON CONFLICT (id) DO NOTHING;

-- 4. Formularios de recolección dummy (CU_011)
INSERT INTO formularios_recoleccion (id, direccion_retiro, comuna, fecha_preferida, franja_horaria, peso_estimado_kg, observaciones, frecuencia)
VALUES
    (1, 'Av. Libertador Bernardo O''Higgins 3363', 'Estación Central', CURRENT_DATE - 1, '09:00 - 13:00', 150.0, 'Cajas apiladas en bodega norte.', 'MENSUAL'),
    (2, 'Av. Providencia 1820, piso 3', 'Providencia', CURRENT_DATE + 3, '14:00 - 18:00', 200.0, 'Ingresar por portón lateral de carga.', 'SEMANAL'),
    (3, 'Camino a Melipilla 7420', 'Maipú', CURRENT_DATE + 4, '09:00 - 13:00', 80.0, 'Bolsas de PET compactado.', 'UNICA'),
    (4, 'Av. Irarrázaval 2950', 'Ñuñoa', CURRENT_DATE + 5, '14:00 - 18:00', 35.0, 'Dos bidones sellados de 20L.', 'MENSUAL'),
    (5, 'Moneda 1140, oficina 402', 'Santiago', CURRENT_DATE, '09:00 - 13:00', 20.0, 'Solicitar autorización en conserjería.', 'UNICA'),
    (6, 'Alameda 2120', 'Santiago', CURRENT_DATE + 7, '14:00 - 18:00', 50.0, 'Retiro cancelado por cambio de agenda.', 'UNICA')
ON CONFLICT (id) DO NOTHING;

-- 5. Contratos de servicio dummy (CU_010) en distintos estados operativos
INSERT INTO contratos_servicio (
    id, codigo_seguimiento, fecha_contratacion, monto_total, estado,
    cliente_id, servicio_id, formulario_id,
    fecha_programada, encargado, ruta, peso_real_kg, fecha_efectiva, motivo_cancelacion,
    fecha_aceptacion_politica, nombre_servicio_contratado, material_contratado, tarifa_aplicada, unidad_aplicada
)
VALUES
    (1, 'PVAP-DUMMY-0001', CURRENT_TIMESTAMP - INTERVAL '5 days', 21420.00, 'COMPLETADO',
     1, 1, 1,
     CURRENT_DATE - 1, 'Carlos Muñoz', 'Ruta Poniente 01', 148.50, CURRENT_TIMESTAMP - INTERVAL '1 day', NULL,
     CURRENT_TIMESTAMP - INTERVAL '5 days', 'Recolección de papel', 'Papel', 120.00, 'kg'),

    (2, 'PVAP-DUMMY-0002', CURRENT_TIMESTAMP - INTERVAL '2 days', 23800.00, 'PENDIENTE_RECOLECCION',
     1, 2, 2,
     NULL, NULL, NULL, NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '2 days', 'Recolección de cartón', 'Cartón', 100.00, 'kg'),

    (3, 'PVAP-DUMMY-0003', CURRENT_TIMESTAMP - INTERVAL '1 day', 17136.00, 'PROGRAMADO',
     2, 3, 3,
     CURRENT_DATE + 4, 'Andrea Rojas', 'Ruta Sur-Poniente', NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '1 day', 'Recolección de plástico', 'Plástico', 180.00, 'kg'),

    (4, 'PVAP-DUMMY-0004', CURRENT_TIMESTAMP - INTERVAL '12 hours', 10710.00, 'PROGRAMADO',
     2, 4, 4,
     CURRENT_DATE + 5, 'Carlos Muñoz', 'Ruta Oriente 02', NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '12 hours', 'Recolección de aceite', 'Aceite', 9000.00, 'retiro'),

    (5, 'PVAP-DUMMY-0005', CURRENT_TIMESTAMP - INTERVAL '6 hours', 17850.00, 'EN_PROCESO',
     1, 5, 5,
     CURRENT_DATE, 'Luis Pérez', 'Ruta Centro 03', NULL, NULL, NULL,
     CURRENT_TIMESTAMP - INTERVAL '6 hours', 'Recolección de químicos', 'Químico', 15000.00, 'retiro'),

    (6, 'PVAP-DUMMY-0006', CURRENT_TIMESTAMP - INTERVAL '3 days', 7140.00, 'CANCELADO',
     2, 1, 6,
     NULL, NULL, NULL, NULL, NULL, 'Cliente reprograma el retiro para el próximo mes.',
     CURRENT_TIMESTAMP - INTERVAL '3 days', 'Recolección de papel', 'Papel', 120.00, 'kg')
ON CONFLICT (id) DO NOTHING;

-- 6. Documentos tributarios simulados dummy (Gestionar facturación: ACEPTADO, PENDIENTE, RECHAZADO; Factura y Boleta)
INSERT INTO documentos_tributarios_simulados (
    id, folio_simulado, tipo_documento, fecha_emision,
    monto_neto, iva, monto_total,
    rut_receptor, razon_social_receptor, estado_sii_simulado, giro, intentos, detalle_recepcion, contrato_id
)
VALUES
    (1, 'PVAP-D-00000001', 'FACTURA_SIMULADA', CURRENT_TIMESTAMP - INTERVAL '5 days',
     18000.00, 3420.00, 21420.00,
     '76.123.456-0', 'Oficinas Centrales Ltda.', 'ACEPTADO', 'Servicios administrativos', 1, 'Recepción simulada aceptada.', 1),

    (2, 'PVAP-D-00000002', 'FACTURA_SIMULADA', NULL,
     20000.00, 3800.00, 23800.00,
     '76.987.654-5', 'Editorial Norte SpA', 'PENDIENTE', 'Impresión y papelería', 1, 'Tiempo de espera simulado. Puedes reintentar.', 2),

    (3, 'PVAP-D-00000003', 'BOLETA_SIMULADA', NULL,
     14400.00, 2736.00, 17136.00,
     '22.222.222-2', 'Empresa PapelSur SpA', 'RECHAZADO', NULL, 1, 'Rechazo simulado. Puedes reintentar.', 3),

    (4, 'PVAP-D-00000004', 'FACTURA_SIMULADA', CURRENT_TIMESTAMP - INTERVAL '12 hours',
     9000.00, 1710.00, 10710.00,
     '77.555.444-4', 'Cocina Industrial Ñuñoa S.A.', 'ACEPTADO', 'Elaboración de alimentos', 1, 'Recepción simulada aceptada.', 4),

    (5, 'PVAP-D-00000005', 'FACTURA_SIMULADA', CURRENT_TIMESTAMP - INTERVAL '6 hours',
     15000.00, 2850.00, 17850.00,
     '76.123.456-0', 'Laboratorio Santiago SpA', 'ACEPTADO', 'Análisis técnicos', 1, 'Recepción simulada aceptada.', 5),

    (6, 'PVAP-D-00000006', 'BOLETA_SIMULADA', CURRENT_TIMESTAMP - INTERVAL '3 days',
     6000.00, 1140.00, 7140.00,
     '22.222.222-2', 'Empresa PapelSur SpA', 'ACEPTADO', NULL, 1, 'Recepción simulada aceptada.', 6)
ON CONFLICT (id) DO NOTHING;

-- Sincronizar secuencias para evitar colisiones de ID al crear nuevos registros desde la app
SELECT setval(pg_get_serial_sequence('usuarios', 'id'), COALESCE((SELECT MAX(id) FROM usuarios), 1));
SELECT setval(pg_get_serial_sequence('categorias_material', 'id'), COALESCE((SELECT MAX(id) FROM categorias_material), 1));
SELECT setval(pg_get_serial_sequence('servicios_reciclaje', 'id'), COALESCE((SELECT MAX(id) FROM servicios_reciclaje), 1));
SELECT setval(pg_get_serial_sequence('formularios_recoleccion', 'id'), COALESCE((SELECT MAX(id) FROM formularios_recoleccion), 1));
SELECT setval(pg_get_serial_sequence('contratos_servicio', 'id'), COALESCE((SELECT MAX(id) FROM contratos_servicio), 1));
SELECT setval(pg_get_serial_sequence('documentos_tributarios_simulados', 'id'), COALESCE((SELECT MAX(id) FROM documentos_tributarios_simulados), 1));

COMMIT;

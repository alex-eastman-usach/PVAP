-- Migración Hito 4: vigencia del contrato (rango de fechas) y solicitud de cancelación con validación administrativa.
ALTER TABLE contratos_servicio
    ADD COLUMN IF NOT EXISTS fecha_termino DATE,
    ADD COLUMN IF NOT EXISTS solicitud_cancelacion BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS motivo_solicitud_cancelacion VARCHAR(400),
    ADD COLUMN IF NOT EXISTS respuesta_cancelacion VARCHAR(400);

-- Completar fecha_termino en contratos ya existentes según su frecuencia.
UPDATE contratos_servicio c
SET fecha_termino = CASE f.frecuencia
    WHEN 'SEMANAL' THEN (COALESCE(c.fecha_programada, f.fecha_preferida) + INTERVAL '6 days')::date
    WHEN 'MENSUAL' THEN (COALESCE(c.fecha_programada, f.fecha_preferida) + INTERVAL '1 month')::date
    ELSE COALESCE(c.fecha_programada, f.fecha_preferida)
END
FROM formularios_recoleccion f
WHERE c.formulario_id = f.id
  AND c.fecha_termino IS NULL;

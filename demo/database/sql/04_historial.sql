-- Historial de nuevos intentos. Los documentos existentes se conservan sin inventar fechas.
CREATE TABLE IF NOT EXISTS intentos_documento (
    documento_id BIGINT NOT NULL REFERENCES documentos_tributarios_simulados(id) ON DELETE CASCADE,
    numero INTEGER NOT NULL CHECK (numero > 0),
    fecha TIMESTAMP(6),
    estado VARCHAR(30) NOT NULL,
    detalle VARCHAR(200),
    PRIMARY KEY (documento_id, numero)
);

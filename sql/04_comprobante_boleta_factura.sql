-- =====================================================================
-- SIGEPPI - Actualización 2026-11-28
-- Ejecutar SOLO si la base de datos ya existía (creada con la versión anterior
-- de 01_sigeppi_db.sql). Si la crea desde cero con el 01 nuevo, no hace falta.
--   * Boleta o factura: el comprobante guarda el documento del cliente.
--       - BOLETA : DNI de 8 dígitos, opcional (queda NULL si el cliente no lo da).
--       - FACTURA: RUC de 11 dígitos, obligatorio.
--   * Las boletas ya emitidas siguen siendo válidas (documento NULL).
-- Se puede ejecutar varias veces sin error.
-- =====================================================================
ALTER TABLE tb_comprobante ADD COLUMN IF NOT EXISTS com_documento VARCHAR(11);

ALTER TABLE tb_comprobante DROP CONSTRAINT IF EXISTS ck_comprobante_documento;
ALTER TABLE tb_comprobante ADD CONSTRAINT ck_comprobante_documento CHECK (
    (com_tipo = 'BOLETA'  AND (com_documento IS NULL OR com_documento ~ '^[0-9]{8}$'))
 OR (com_tipo = 'FACTURA' AND com_documento ~ '^[0-9]{11}$')
);

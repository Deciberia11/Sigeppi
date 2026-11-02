-- =====================================================================
-- SIGEPPI - Actualización 2026-10-31
-- Ejecutar SOLO si la base de datos ya existía (creada con la versión anterior
-- de 01_sigeppi_db.sql). Si la crea desde cero con el 01 nuevo, no hace falta.
--   * Perfil del usuario: correo, teléfono y foto.
--   * Fecha de registro del usuario (para el filtro por fechas).
--   * Índices para que la búsqueda de usuarios siga rápida con muchos registros.
-- Se puede ejecutar varias veces sin error.
-- =====================================================================
ALTER TABLE tb_usuario ADD COLUMN IF NOT EXISTS usu_correo         VARCHAR(100);
ALTER TABLE tb_usuario ADD COLUMN IF NOT EXISTS usu_telefono       VARCHAR(15);
ALTER TABLE tb_usuario ADD COLUMN IF NOT EXISTS usu_foto           BYTEA;
ALTER TABLE tb_usuario ADD COLUMN IF NOT EXISTS usu_foto_tipo      VARCHAR(30);
ALTER TABLE tb_usuario ADD COLUMN IF NOT EXISTS usu_fecha_registro TIMESTAMP NOT NULL DEFAULT NOW();

CREATE INDEX IF NOT EXISTS ix_usuario_rol      ON tb_usuario (rol_id, usu_estado);
CREATE INDEX IF NOT EXISTS ix_usuario_registro ON tb_usuario (usu_fecha_registro);

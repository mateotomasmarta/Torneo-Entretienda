-- V8: revocación de los JWT del panel.
--
-- version_token: va en cada token (claim "ver"). Al cambiar la contraseña o el rol de un usuario se
-- incrementa y todos sus tokens anteriores dejan de valer.
-- token_revocado: los tokens cerrados con "Salir" (por su jti) hasta que vencen. Así el logout corta
-- solo esa sesión, no las de otros dispositivos con el mismo usuario.

ALTER TABLE usuario
    ADD COLUMN version_token INTEGER NOT NULL DEFAULT 0;

CREATE TABLE token_revocado (
    jti        VARCHAR(64) PRIMARY KEY,
    expira_en  TIMESTAMPTZ NOT NULL
);

CREATE INDEX ix_token_revocado_expira ON token_revocado (expira_en);

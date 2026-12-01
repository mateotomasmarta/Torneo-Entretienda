-- V6: usuarios de tienda. Además de los admins (que salen de las variables de entorno), cada tienda
-- puede tener usuarios que solo manejan las fechas de esa tienda. Los crea un admin desde el panel.

ALTER TABLE usuario
    ADD COLUMN rol        VARCHAR(10) NOT NULL DEFAULT 'ADMIN'
                          CONSTRAINT ck_usuario_rol CHECK (rol IN ('ADMIN', 'TIENDA')),
    ADD COLUMN tienda_id  BIGINT REFERENCES tienda (id),
    -- un usuario de tienda tiene su tienda; un admin no tiene ninguna
    ADD CONSTRAINT ck_usuario_tienda CHECK ((rol = 'TIENDA') = (tienda_id IS NOT NULL));

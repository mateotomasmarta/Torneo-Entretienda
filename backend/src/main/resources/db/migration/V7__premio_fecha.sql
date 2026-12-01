-- V7: premios de cada fecha, por puesto. Los carga la tienda (o el admin) en texto libre: cada
-- tienda da lo suyo (crédito en la tienda, sobres...). Solo se muestran: no cambian puntos ni tablas.

CREATE TABLE premio_fecha (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    fecha_id     BIGINT       NOT NULL REFERENCES fecha (id) ON DELETE CASCADE,
    posicion     INTEGER      NOT NULL CONSTRAINT ck_premio_posicion CHECK (posicion BETWEEN 1 AND 32),
    descripcion  VARCHAR(120) NOT NULL,

    CONSTRAINT uq_premio_fecha_posicion UNIQUE (fecha_id, posicion)
);

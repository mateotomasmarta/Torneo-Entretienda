-- =====================================================================
-- V2: ajustes al formato real de la API de TopDeck (verificado en T3)
-- =====================================================================

-- 1) TopDeck identifica las rondas con un número (1, 2, 3...) en las suizas
--    y con un texto en los playoffs ("Top 8", "Finals").
--      ronda          = número de orden para ordenar (lo calcula el sistema)
--      etiqueta_ronda = lo que manda TopDeck, tal cual, para mostrar
ALTER TABLE partido ADD COLUMN etiqueta_ronda VARCHAR(30);

UPDATE partido SET etiqueta_ronda = ronda::text;

ALTER TABLE partido ALTER COLUMN etiqueta_ronda SET NOT NULL;

-- 2) opponentWinRate llega sin redondear (por ejemplo 0.4444444444444444).
--    Se guardan 10 decimales para que el promedio del desempate no dependa
--    de un redondeo intermedio.
ALTER TABLE resultado_fecha ALTER COLUMN dato_oponente TYPE NUMERIC(12, 10);

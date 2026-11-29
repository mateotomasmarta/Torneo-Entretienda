-- =====================================================================
-- V4: detalle de cada partido para el perfil, el cara a cara y la vista en vivo.
--   mesa            número de mesa en TopDeck (null en la mesa de byes)
--   games_ganador   games que ganó el ganador (winner_games), en partidos 1 contra 1
--   games_perdedor  games que ganó el perdedor (loser_games)
--   en_juego        true si TopDeck todavía no tiene resultado (distingue "en juego" de "empate")
-- Las fechas ya cargadas los completan al re-sincronizarse.
-- =====================================================================

ALTER TABLE partido ADD COLUMN mesa INTEGER;
ALTER TABLE partido ADD COLUMN games_ganador INTEGER;
ALTER TABLE partido ADD COLUMN games_perdedor INTEGER;
ALTER TABLE partido ADD COLUMN en_juego BOOLEAN NOT NULL DEFAULT FALSE;

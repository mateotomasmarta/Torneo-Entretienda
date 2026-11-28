-- =====================================================================
-- V3: hora de inicio del torneo según TopDeck (startDate).
-- Sirve para empezar a consultar una fecha PROXIMA solo cuando falta poco.
-- =====================================================================

ALTER TABLE fecha ADD COLUMN inicio TIMESTAMPTZ;

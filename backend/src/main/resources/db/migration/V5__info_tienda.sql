-- V5: información pública de cada tienda (día en que juega y dirección)

ALTER TABLE tienda
    ADD COLUMN dia_juego  VARCHAR(15),
    ADD COLUMN direccion  VARCHAR(200);

UPDATE tienda SET dia_juego = 'Lunes',
                  direccion = 'Zapiola 2041, C1428 CXC, Cdad. Autónoma de Buenos Aires'
 WHERE regla = 'DEALERS';
UPDATE tienda SET dia_juego = 'Martes',
                  direccion = 'Av. Cabildo 3652, C1429AAU Cdad. Autónoma de Buenos Aires'
 WHERE regla = 'ANTIGUA';
UPDATE tienda SET dia_juego = 'Viernes',
                  direccion = 'Solís 523, C1008 Cdad. Autónoma de Buenos Aires'
 WHERE regla = 'CITADEL';

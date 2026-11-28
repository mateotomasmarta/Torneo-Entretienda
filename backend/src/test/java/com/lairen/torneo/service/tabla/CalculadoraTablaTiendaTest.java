package com.lairen.torneo.service.tabla;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;

import com.lairen.torneo.service.regla.AntiguaRegla;
import com.lairen.torneo.service.regla.CitadelRegla;
import com.lairen.torneo.service.regla.DealersRegla;
import com.lairen.torneo.service.tabla.FilaTabla.FechaDeJugador;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CalculadoraTablaTiendaTest {

    static final long MATEO = 1, CARLOS = 2, ANA = 3, BETO = 4, LUCIA = 5;
    static final Map<Long, String> NOMBRES = Map.of(
            MATEO, "Mateo", CARLOS, "Carlos", ANA, "Ana", BETO, "beto", LUCIA, "Lucía");

    static ResultadoEnFecha r(long jugador, int posicion, int puntos, String dato) {
        return new ResultadoEnFecha(jugador, posicion, puntos, dato == null ? null : new BigDecimal(dato));
    }

    static FechaParaTabla fecha(long id, ResultadoEnFecha... resultados) {
        return new FechaParaTabla(id, List.of(resultados));
    }

    static PartidoParaTabla gano(long ganador, long perdedor) {
        return new PartidoParaTabla(ganador, perdedor, ganador);
    }

    @Nested
    class EjemploDelReadme {

        // Dealers: Mateo 15, 12, ausente, 9 / Carlos 10, 8, 14, 11
        final List<FechaParaTabla> fechas = List.of(
                fecha(10, r(MATEO, 1, 15, "0.5"), r(CARLOS, 2, 10, "0.5")),
                fecha(11, r(MATEO, 1, 12, "0.5"), r(CARLOS, 2, 8, "0.5")),
                fecha(12, r(CARLOS, 1, 14, "0.5")),
                fecha(13, r(CARLOS, 1, 11, "0.5"), r(MATEO, 2, 9, "0.5")));

        @Test
        void armaLaTablaConPosicionFechasJugadasYTotal() {
            List<FilaTabla> tabla = CalculadoraTablaTienda.calcular(new DealersRegla(), fechas, List.of(), NOMBRES);

            assertThat(tabla)
                    .extracting(FilaTabla::posicion, FilaTabla::nombre, FilaTabla::fechasJugadas, FilaTabla::total)
                    .containsExactly(
                            tuple(1, "Mateo", 3, 39),
                            tuple(2, "Carlos", 4, 38));
        }

        @Test
        void elDetalleMarcaLaAusenciaYLaFechaDescartada() {
            FilaTabla mateo = CalculadoraTablaTienda.calcular(new DealersRegla(), fechas, List.of(), NOMBRES).get(0);

            assertThat(mateo.fechas())
                    .extracting(FechaDeJugador::fechaId, FechaDeJugador::puntos, FechaDeJugador::valor,
                            FechaDeJugador::descartada)
                    .containsExactly(
                            tuple(10L, 15, 16, false),
                            tuple(11L, 12, 13, false),
                            tuple(12L, null, 0, true),
                            tuple(13L, 9, 10, false));
        }

        @Test
        void soloParticipanLosQueJugaronAlgunaFecha() {
            List<FilaTabla> tabla = CalculadoraTablaTienda.calcular(new CitadelRegla(), fechas, List.of(), NOMBRES);

            assertThat(tabla).extracting(FilaTabla::jugadorId).containsExactlyInAnyOrder(MATEO, CARLOS);
        }
    }

    @Nested
    class Desempates {

        @Test
        void primeroDesempataElPromedioDeOponente() {
            List<FechaParaTabla> fechas = List.of(
                    fecha(10, r(MATEO, 1, 6, "0.5000000000"), r(CARLOS, 2, 6, "0.6000000000")));

            List<FilaTabla> tabla = CalculadoraTablaTienda.calcular(new CitadelRegla(), fechas, List.of(), NOMBRES);

            assertThat(tabla).extracting(FilaTabla::posicion, FilaTabla::nombre)
                    .containsExactly(tuple(1, "Carlos"), tuple(2, "Mateo"));
        }

        @Test
        void elPromedioDeOponenteNoUsaLasFechasDescartadas() {
            // Dealers: Mateo 7 (dato 0.9) y 10 (dato 0.1) -> cuenta solo el 10, promedio 0.1
            //          Carlos 10 (dato 0.3) y 7 (dato 0.2) -> cuenta solo el 10, promedio 0.3
            // Con las descartadas, Mateo tendría 0.5 y Carlos 0.25.
            List<FechaParaTabla> fechas = List.of(
                    fecha(10, r(MATEO, 2, 6, "0.9"), r(CARLOS, 1, 9, "0.3")),
                    fecha(11, r(MATEO, 1, 9, "0.1"), r(CARLOS, 2, 6, "0.2")));

            List<FilaTabla> tabla = CalculadoraTablaTienda.calcular(new DealersRegla(), fechas, List.of(), NOMBRES);

            assertThat(tabla).extracting(FilaTabla::nombre, FilaTabla::total, FilaTabla::promedioOponente)
                    .containsExactly(
                            tuple("Carlos", 10, new BigDecimal("0.3000000000")),
                            tuple("Mateo", 10, new BigDecimal("0.1000000000")));
        }

        @Test
        void sinDatoDeOponenteQuedaUltimoEntreLosEmpatados() {
            List<FechaParaTabla> fechas = List.of(fecha(10, r(MATEO, 1, 6, null), r(CARLOS, 2, 6, "0.1")));

            List<FilaTabla> tabla = CalculadoraTablaTienda.calcular(new CitadelRegla(), fechas, List.of(), NOMBRES);

            assertThat(tabla).extracting(FilaTabla::nombre).containsExactly("Carlos", "Mateo");
        }

        @Test
        void despuesDesempataElCaraACara() {
            List<FechaParaTabla> fechas = List.of(fecha(10, r(MATEO, 1, 6, "0.5"), r(CARLOS, 2, 6, "0.5")));

            List<FilaTabla> tabla = CalculadoraTablaTienda.calcular(new CitadelRegla(), fechas,
                    List.of(gano(CARLOS, MATEO)), NOMBRES);

            assertThat(tabla).extracting(FilaTabla::posicion, FilaTabla::nombre)
                    .containsExactly(tuple(1, "Carlos"), tuple(2, "Mateo"));
        }

        @Test
        void conTresEmpatadosElCaraACaraEsUnaMiniLiga() {
            List<FechaParaTabla> fechas = List.of(
                    fecha(10, r(MATEO, 1, 6, "0.5"), r(CARLOS, 2, 6, "0.5"), r(LUCIA, 3, 6, "0.5")));
            List<PartidoParaTabla> partidos = List.of(
                    gano(LUCIA, MATEO), gano(LUCIA, CARLOS), gano(MATEO, CARLOS),
                    new PartidoParaTabla(CARLOS, null, CARLOS)); // un bye no suma en el cara a cara

            List<FilaTabla> tabla = CalculadoraTablaTienda.calcular(new CitadelRegla(), fechas, partidos, NOMBRES);

            assertThat(tabla).extracting(FilaTabla::posicion, FilaTabla::nombre)
                    .containsExactly(tuple(1, "Lucía"), tuple(2, "Mateo"), tuple(3, "Carlos"));
        }

        @Test
        void unEmpateEnElPartidoNoCuentaComoVictoria() {
            List<FechaParaTabla> fechas = List.of(fecha(10, r(MATEO, 2, 6, "0.5"), r(CARLOS, 1, 6, "0.5")));

            List<FilaTabla> tabla = CalculadoraTablaTienda.calcular(new CitadelRegla(), fechas,
                    List.of(new PartidoParaTabla(MATEO, CARLOS, null)), NOMBRES);

            // sigue empatado en el cara a cara: desempata el mejor puesto (Carlos salió 1º)
            assertThat(tabla).extracting(FilaTabla::nombre).containsExactly("Carlos", "Mateo");
        }

        @Test
        void despuesDesempataElMejorPuestoEnUnaFechaQueCuente() {
            // Antigua con 2 fechas: cuenta solo la mejor de cada uno
            List<FechaParaTabla> fechas = List.of(
                    fecha(10, r(MATEO, 3, 6, "0.5"), r(CARLOS, 4, 3, "0.5")),
                    fecha(11, r(CARLOS, 2, 6, "0.5"), r(MATEO, 5, 3, "0.5")));

            List<FilaTabla> tabla = CalculadoraTablaTienda.calcular(new AntiguaRegla(), fechas, List.of(), NOMBRES);

            // los dos suman 6; Carlos salió 2º en la fecha que le cuenta y Mateo 3º
            assertThat(tabla).extracting(FilaTabla::nombre, FilaTabla::total)
                    .containsExactly(tuple("Carlos", 6), tuple("Mateo", 6));
        }

        @Test
        void siSigueIgualCompartenPosicionEnOrdenAlfabetico() {
            List<FechaParaTabla> fechas = List.of(
                    fecha(10, r(BETO, 1, 6, "0.5"), r(MATEO, 3, 3, "0.5")),
                    fecha(11, r(ANA, 1, 6, "0.5")));

            List<FilaTabla> tabla = CalculadoraTablaTienda.calcular(new CitadelRegla(), fechas, List.of(), NOMBRES);

            // Ana y beto: mismo total, promedio y mejor puesto -> comparten el 1º (sin importar mayúsculas)
            assertThat(tabla).extracting(FilaTabla::posicion, FilaTabla::nombre)
                    .containsExactly(tuple(1, "Ana"), tuple(1, "beto"), tuple(3, "Mateo"));
        }
    }
}

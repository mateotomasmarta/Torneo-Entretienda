package com.lairen.torneo.service.sync;

import java.util.ArrayList;
import java.util.List;

/**
 * Número de orden de cada ronda. TopDeck manda las suizas como número ("1", "2", "3") y los
 * playoffs como texto ("Top 8", "Finals"). Los playoffs van después de la última suiza, en el
 * orden en que vienen:  ["1", "2", "3", "Top 4", "Finals"]  ->  [1, 2, 3, 4, 5]
 */
public final class OrdenRondas {

    private OrdenRondas() {
    }

    public static List<Integer> calcular(List<String> etiquetas) {
        int ultimaSuiza = etiquetas.stream()
                .map(OrdenRondas::comoNumero)
                .filter(n -> n != null)
                .mapToInt(Integer::intValue)
                .max()
                .orElse(0);

        List<Integer> orden = new ArrayList<>();
        int siguientePlayoff = ultimaSuiza + 1;
        for (String etiqueta : etiquetas) {
            Integer numero = comoNumero(etiqueta);
            orden.add(numero != null ? numero : siguientePlayoff++);
        }
        return orden;
    }

    private static Integer comoNumero(String etiqueta) {
        if (etiqueta == null) {
            return null;
        }
        try {
            int n = Integer.parseInt(etiqueta.trim());
            return n > 0 ? n : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

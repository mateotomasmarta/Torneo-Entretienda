package com.lairen.torneo.service.sync;

import com.lairen.torneo.service.DatoInvalidoException;
import java.net.URI;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Extrae el TID de lo que pega el admin (RF-01): el link de TopDeck o el TID solo.
 *
 *   https://topdeck.gg/event/mini-liga-2-fecha-4  ->  mini-liga-2-fecha-4
 *   topdeck.gg/event/mini-liga-2-fecha-4?tab=x    ->  mini-liga-2-fecha-4
 *   mini-liga-2-fecha-4                           ->  mini-liga-2-fecha-4
 */
public final class Tid {

    private static final Pattern TID_VALIDO = Pattern.compile("[A-Za-z0-9_-]{1,100}");
    private static final List<String> SEGMENTOS_PREVIOS = List.of("event", "bracket");

    private Tid() {
    }

    public static String extraer(String linkOTid) {
        if (linkOTid == null || linkOTid.isBlank()) {
            throw new DatoInvalidoException("Falta el link o el TID del torneo");
        }
        String texto = linkOTid.trim();

        if (TID_VALIDO.matcher(texto).matches()) {
            return texto;
        }
        if (texto.contains("topdeck.gg")) {
            String conEsquema = texto.startsWith("http") ? texto : "https://" + texto;
            String[] segmentos;
            try {
                segmentos = URI.create(conEsquema).getPath().split("/");
            } catch (IllegalArgumentException e) {
                throw invalido(linkOTid);
            }
            for (int i = 0; i < segmentos.length - 1; i++) {
                if (SEGMENTOS_PREVIOS.contains(segmentos[i]) && TID_VALIDO.matcher(segmentos[i + 1]).matches()) {
                    return segmentos[i + 1];
                }
            }
        }
        throw invalido(linkOTid);
    }

    private static DatoInvalidoException invalido(String linkOTid) {
        return new DatoInvalidoException("No se reconoce un torneo de TopDeck en: " + linkOTid
                + ". Pegá el link (https://topdeck.gg/event/...) o el TID.");
    }
}

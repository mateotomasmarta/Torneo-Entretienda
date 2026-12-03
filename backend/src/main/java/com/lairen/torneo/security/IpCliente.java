package com.lairen.torneo.security;

import jakarta.servlet.http.HttpServletRequest;

/**
 * La IP de quien hace el pedido. En Render la app está detrás de un proxy, así que la conexión llega
 * siempre desde el proxy y la IP real viene en X-Forwarded-For (la primera de la lista).
 *
 * Ojo: ese header lo puede escribir el cliente, así que los límites por IP frenan el abuso común pero
 * no a alguien decidido a falsificarlo. Por eso el login tiene además un límite por usuario, que no
 * depende de la IP.
 */
public final class IpCliente {

    private IpCliente() {
    }

    public static String de(HttpServletRequest request) {
        String reenviada = request.getHeader("X-Forwarded-For");
        if (reenviada != null && !reenviada.isBlank()) {
            String primera = reenviada.split(",", 2)[0].trim();
            if (!primera.isEmpty() && primera.length() <= 45) {   // 45: el largo máximo de una IPv6 escrita
                return primera;
            }
        }
        return request.getRemoteAddr();
    }
}

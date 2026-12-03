package com.lairen.torneo.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpMethod;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Límite de pedidos a /api/** por IP (seguridad.limites.api-por-ip), para que nadie sature el back
 * pidiendo tablas en loop. El límite es holgado: muchos jugadores mirando la fecha en vivo desde el
 * wifi de la tienda comparten la IP, y cada uno hace unos pocos pedidos por minuto.
 *
 * Va dentro de la cadena de Spring Security, después de CORS: así el 429 llega al front con los headers
 * de CORS y el front puede mostrar el mensaje (si no, lo vería como "sin conexión").
 */
class FiltroLimiteApi extends OncePerRequestFilter {

    private final LimitadorPorClave limitador;
    private final long segundos;

    FiltroLimiteApi(LimitesProperties.Limite limite) {
        this.limitador = limite.limitador();
        this.segundos = Math.max(1, limite.ventana().toSeconds());
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/") || HttpMethod.OPTIONS.matches(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (limitador.consumir(IpCliente.de(request))) {
            chain.doFilter(request, response);
            return;
        }
        RespuestasSeguridad.demasiadosPedidos(request, response, segundos);
    }
}

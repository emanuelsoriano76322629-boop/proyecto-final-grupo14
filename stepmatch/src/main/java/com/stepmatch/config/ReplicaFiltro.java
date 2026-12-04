package com.stepmatch.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Agrega a cada respuesta el encabezado X-Replica con el nombre de host del contenedor,
 * para ver en la demo de balanceo qué réplica atendió la petición.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ReplicaFiltro extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        response.setHeader("X-Replica", ReplicaInfo.nombre());
        chain.doFilter(request, response);
    }
}
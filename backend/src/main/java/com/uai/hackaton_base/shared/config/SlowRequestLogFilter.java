package com.uai.hackaton_base.shared.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Avisa en la consola de las peticiones que tardan demasiado, con cuánto tardó cada una en el backend.
 * Sirve para saber dónde está la demora: si aquí sale un tiempo corto y la pantalla tarda, la espera está
 * en la red entre el navegador y el backend; si aquí sale largo, está entre el backend y la base de datos.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SlowRequestLogFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(SlowRequestLogFilter.class);

    private final long thresholdMs;

    public SlowRequestLogFilter(@Value("${app.slow-request-ms:800}") long thresholdMs) {
        this.thresholdMs = thresholdMs;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        long start = System.nanoTime();
        try {
            filterChain.doFilter(request, response);
        } finally {
            long elapsedMs = (System.nanoTime() - start) / 1_000_000;
            if (elapsedMs >= thresholdMs) {
                log.warn("Petición lenta: {} {} tardó {} ms", request.getMethod(), request.getRequestURI(), elapsedMs);
            }
        }
    }
}

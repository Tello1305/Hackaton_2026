package com.uai.hackaton_base.shared.config;

import com.uai.hackaton_base.support.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Desde qué direcciones puede llamar el frontend al backend.
 * En desarrollo vale cualquier puerto del propio equipo: Vite cambia de puerto solo si el 5173 está ocupado.
 */
class CorsTest extends ApiTestSupport {

    @ParameterizedTest
    @ValueSource(strings = {"http://localhost:5173", "http://localhost:5174", "http://localhost:3000", "http://127.0.0.1:5173"})
    void aceptaElFrontendEnCualquierPuertoDelPropioEquipo(String origin) throws Exception {
        mockMvc.perform(options("/api/auth/login")
                        .header("Origin", origin)
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", origin));
    }

    @Test
    void rechazaUnaPaginaDeOtroSitio() throws Exception {
        for (String origin : new String[]{"https://otro-sitio.com", "http://localhost.otro-sitio.com:5173"}) {
            mockMvc.perform(options("/api/auth/login")
                            .header("Origin", origin)
                            .header("Access-Control-Request-Method", "POST"))
                    .andExpect(status().isForbidden())
                    .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
        }
    }
}

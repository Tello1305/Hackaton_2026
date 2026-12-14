package com.uai.hackaton_base.modules.reports;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Si la IA falla, el reporte se genera igual con un resumen automático, y después se puede redactar con IA. */
@Import(DeployReportWithoutAiTest.BrokenModelConfig.class)
class DeployReportWithoutAiTest extends ReportTestSupport {

    static final AtomicBoolean AI_WORKS = new AtomicBoolean(false);

    @TestConfiguration
    static class BrokenModelConfig {
        @Bean
        @Primary
        ChatModel brokenChatModel() {
            return prompt -> {
                if (!AI_WORKS.get()) {
                    throw new IllegalStateException("sin conexión con la IA");
                }
                return new ChatResponse(List.of(new Generation(new AssistantMessage("Resumen escrito por la IA."))));
            };
        }
    }

    @Test
    void sinIaElReporteSeGeneraConUnResumenAutomatico() throws Exception {
        String admin = adminToken();
        Integer portal = createRequirement(admin, "Portal de clientes");
        Integer mails = createRequirement(admin, "Avisos por correo");
        addProgress(admin, portal, "Inicio de sesión listo", 40);
        addProgress(admin, portal, "Perfil listo", 55);
        addProgress(admin, mails, "Plantilla aprobada", 20);
        addRisk(admin, mails, "Falta el dominio de correo");

        String body = generate(admin, "{}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.aiGenerated").value(false))
                .andExpect(jsonPath("$.data.summary").value("""
                        En este periodo se registraron 3 avances en 2 requerimientos. \
                        Se registraron 2 requerimientos nuevos. Queda 1 riesgo abierto.
                        - REQ-%03d Portal de clientes: pasó de 0%% a 55%%
                        - REQ-%03d Avisos por correo: pasó de 0%% a 20%%""".formatted(portal, mails)))
                .andExpect(jsonPath("$.data.stats.updates").value(3))
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(body, "$.data.id");

        // La IA sigue caída: se avisa y el resumen automático se conserva
        mockMvc.perform(withToken(post("/api/reports/" + id + "/summary"), admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "La IA no respondió. Revisa la conexión a internet y la clave de la IA, y vuelve a intentarlo"));

        // Cuando la IA vuelve, se puede redactar el mismo reporte
        AI_WORKS.set(true);
        mockMvc.perform(withToken(post("/api/reports/" + id + "/summary"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.aiGenerated").value(true))
                .andExpect(jsonPath("$.data.summary").value("Resumen escrito por la IA."))
                .andExpect(jsonPath("$.data.stats.updates").value(3));
    }
}

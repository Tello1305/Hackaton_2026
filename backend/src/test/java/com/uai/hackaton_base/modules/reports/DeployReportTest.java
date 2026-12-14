package com.uai.hackaton_base.modules.reports;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Reporte de despliegue con una IA de mentira que devuelve un texto fijo y guarda lo que recibió.
 * Las pruebas van en orden porque cada reporte empieza donde terminó el anterior.
 */
@Import(DeployReportTest.FakeModelConfig.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class DeployReportTest extends ReportTestSupport {

    static final AtomicReference<String> RECEIVED = new AtomicReference<>("");
    static final String AI_TEXT = "El módulo de ventas ya se puede probar.\n- REQ: queda un riesgo abierto.";

    @TestConfiguration
    static class FakeModelConfig {
        @Bean
        @Primary
        ChatModel fakeChatModel() {
            return prompt -> {
                StringBuilder all = new StringBuilder();
                for (Message message : prompt.getInstructions()) {
                    all.append(message.getMessageType()).append(": ").append(message.getText()).append("\n");
                }
                RECEIVED.set(all.toString());
                return new ChatResponse(List.of(new Generation(new AssistantMessage(AI_TEXT))));
            };
        }
    }

    private static Integer sales;
    private static Integer stock;
    private static Integer firstReport;

    @Test
    @Order(1)
    void sinActividadNoHayNadaQueReportar() throws Exception {
        String admin = adminToken();
        mockMvc.perform(withToken(get("/api/reports/preview").param("projectId", projectId().toString()), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hasActivity").value(false))
                .andExpect(jsonPath("$.data.periodStart").doesNotExist())
                .andExpect(jsonPath("$.data.aiAvailable").value(true));
        generate(admin, "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("No hay actividad nueva desde el último reporte"));
        mockMvc.perform(withToken(get("/api/reports"), admin))
                .andExpect(jsonPath("$.data.content.length()").value(0));
    }

    @Test
    @Order(2)
    void elPrimerReporteCubreTodoDesdeElInicioYLoRedactaLaIa() throws Exception {
        String admin = adminToken();
        sales = createRequirement(admin, "Módulo de ventas");
        stock = createRequirement(admin, "Control de stock");
        createRequirement(admin, "Pedido sin avances");
        addProgress(admin, sales, "Listado de ventas {con llaves} listo", 30);
        addProgress(admin, sales, "Filtro por tienda terminado", 60);
        addProgress(admin, stock, "Entregado y validado", 100);
        addRisk(admin, sales, "El proveedor no entrega el acceso");
        mockMvc.perform(json(withToken(post("/api/requirements/" + stock + "/close"), admin), """
                {"note": "Conforme"}
                """)).andExpect(status().isOk());

        mockMvc.perform(withToken(get("/api/reports/preview").param("projectId", projectId().toString()), admin))
                .andExpect(jsonPath("$.data.hasActivity").value(true))
                .andExpect(jsonPath("$.data.stats.updates").value(3));

        String body = generate(admin, """
                {"name": "Despliegue 1.4"}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Despliegue 1.4"))
                .andExpect(jsonPath("$.data.periodStart").doesNotExist())
                .andExpect(jsonPath("$.data.periodEnd").exists())
                .andExpect(jsonPath("$.data.aiGenerated").value(true))
                .andExpect(jsonPath("$.data.summary").value(AI_TEXT))
                .andExpect(jsonPath("$.data.createdBy.name").value("Administrador"))
                .andExpect(jsonPath("$.data.stats.updates").value(3))
                .andExpect(jsonPath("$.data.stats.requirementsWithProgress").value(2))
                .andExpect(jsonPath("$.data.stats.closed").value(1))
                .andExpect(jsonPath("$.data.stats.created").value(3))
                .andExpect(jsonPath("$.data.stats.openRisks").value(1))
                // Cada requerimiento con su movimiento y sus avances en orden
                .andExpect(jsonPath("$.data.progress.length()").value(2))
                .andExpect(jsonPath("$.data.progress[0].title").value("Módulo de ventas"))
                .andExpect(jsonPath("$.data.progress[0].percentBefore").value(0))
                .andExpect(jsonPath("$.data.progress[0].percentAfter").value(60))
                .andExpect(jsonPath("$.data.progress[0].updates.length()").value(2))
                .andExpect(jsonPath("$.data.progress[0].updates[1].description").value("Filtro por tienda terminado"))
                .andExpect(jsonPath("$.data.progress[1].percentAfter").value(100))
                .andExpect(jsonPath("$.data.closed[0].title").value("Control de stock"))
                .andExpect(jsonPath("$.data.closed[0].closureNote").value("Conforme"))
                .andExpect(jsonPath("$.data.created.length()").value(3))
                .andExpect(jsonPath("$.data.openRisks[0].description").value("El proveedor no entrega el acceso"))
                .andExpect(jsonPath("$.data.openRisks[0].title").value("Módulo de ventas"))
                .andReturn().getResponse().getContentAsString();
        firstReport = JsonPath.read(body, "$.data.id");

        // La IA recibió las instrucciones y los hechos tal cual, incluidas las llaves del texto
        String received = RECEIVED.get();
        assertThat(received).contains("Redactas el resumen de un reporte de avance");
        assertThat(received).contains("desde el inicio del proyecto");
        assertThat(received).contains("\"Módulo de ventas\" (prioridad alta): pasó de 0% a 60%");
        assertThat(received).contains("queda en 30%: Listado de ventas {con llaves} listo");
        assertThat(received).contains("\"Control de stock\", cerrado con 100% de avance. Nota de cierre: Conforme");
        assertThat(received).contains("nivel alto: El proveedor no entrega el acceso. Plan: Plan inicial");
        assertThat(received).contains("\"Pedido sin avances\" (prioridad alta), pedido por Administrador");

        mockMvc.perform(withToken(get("/api/reports"), admin))
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].name").value("Despliegue 1.4"))
                .andExpect(jsonPath("$.data.content[0].updatesCount").value(3))
                .andExpect(jsonPath("$.data.content[0].closedCount").value(1))
                .andExpect(jsonPath("$.data.content[0].openRisksCount").value(1));
    }

    @Test
    @Order(3)
    void elSiguienteReporteEmpiezaDondeTerminoElAnterior() throws Exception {
        String admin = adminToken();
        generate(admin, "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("No hay actividad nueva desde el último reporte"));

        addProgress(admin, sales, "Exportación a PDF lista", 85);

        String first = mockMvc.perform(withToken(get("/api/reports/" + firstReport), admin))
                .andReturn().getResponse().getContentAsString();
        String firstEnd = JsonPath.read(first, "$.data.periodEnd");

        generate(admin, "{}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value(org.hamcrest.Matchers.startsWith("Reporte del ")))
                .andExpect(jsonPath("$.data.periodStart").value(firstEnd))
                // Solo lo nuevo, y partiendo del porcentaje en que quedó el reporte anterior
                .andExpect(jsonPath("$.data.stats.updates").value(1))
                .andExpect(jsonPath("$.data.stats.closed").value(0))
                .andExpect(jsonPath("$.data.stats.created").value(0))
                .andExpect(jsonPath("$.data.progress.length()").value(1))
                .andExpect(jsonPath("$.data.progress[0].percentBefore").value(60))
                .andExpect(jsonPath("$.data.progress[0].percentAfter").value(85))
                .andExpect(jsonPath("$.data.progress[0].updates[0].description").value("Exportación a PDF lista"))
                // El riesgo sigue abierto
                .andExpect(jsonPath("$.data.stats.openRisks").value(1));
    }

    @Test
    @Order(4)
    void unReporteGuardadoNoCambiaAunqueElProyectoSiga() throws Exception {
        String admin = adminToken();
        addProgress(admin, sales, "Avance posterior al primer reporte", 95);

        mockMvc.perform(withToken(get("/api/reports/" + firstReport), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stats.updates").value(3))
                .andExpect(jsonPath("$.data.progress[0].percentAfter").value(60))
                .andExpect(jsonPath("$.data.summary").value(AI_TEXT));
    }

    @Test
    @Order(5)
    void unRiesgoMitigadoDespuesSigueFigurandoAbiertoEnElReporteAnterior() throws Exception {
        String admin = adminToken();
        Integer payments = createRequirement(admin, "Pasarela de pagos");
        Integer risk = addRisk(admin, payments, "Falta el contrato con el banco");
        String body = generate(admin, "{}").andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.stats.openRisks").value(2))
                .andReturn().getResponse().getContentAsString();
        Integer report = JsonPath.read(body, "$.data.id");

        mockMvc.perform(withToken(put("/api/risks/" + risk + "/mitigate"), admin)).andExpect(status().isOk());

        mockMvc.perform(withToken(get("/api/reports/" + report), admin))
                .andExpect(jsonPath("$.data.stats.openRisks").value(2));
        // El siguiente reporte cuenta la mitigación como actividad y ya no lista ese riesgo
        generate(admin, "{}").andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.stats.mitigatedRisks").value(1))
                .andExpect(jsonPath("$.data.stats.openRisks").value(1));
    }

    @Test
    @Order(6)
    void tambienSePuedeElegirElPeriodoPorFechas() throws Exception {
        String admin = adminToken();
        String today = LocalDate.now(ZoneId.of("America/Lima")).toString();

        generate(admin, """
                {"from": "%s", "to": "%s"}
                """.formatted(today, today))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.periodStart").exists())
                .andExpect(jsonPath("$.data.stats.updates").value(5));

        generate(admin, """
                {"from": "2026-01-01", "to": "2026-01-31"}
                """).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("No hay actividad en esas fechas"));
        generate(admin, """
                {"from": "2026-02-10", "to": "2026-02-01"}
                """).andExpect(status().isBadRequest());
        String tomorrow = LocalDate.now(ZoneId.of("America/Lima")).plusDays(1).toString();
        generate(admin, """
                {"from": "%s"}
                """.formatted(tomorrow)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Ese periodo todavía no ha empezado"));
    }

    @Test
    @Order(7)
    void losReportesSonDelEquipoElClienteNoLosVeNiLosGenera() throws Exception {
        String client = tokenFor("cliente-reportes@ibr.com", "USER");
        String technician = tokenFor("tecnico-reportes@waytech.com", "SUPERVISOR");

        mockMvc.perform(withToken(get("/api/reports"), client)).andExpect(status().isForbidden());
        mockMvc.perform(withToken(get("/api/reports/" + firstReport), client)).andExpect(status().isForbidden());
        mockMvc.perform(withToken(get("/api/reports/" + firstReport), technician))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary").value(AI_TEXT));
        generate(client, "{}").andExpect(status().isForbidden());
        mockMvc.perform(withToken(get("/api/reports/preview").param("projectId", projectId().toString()), client)).andExpect(status().isForbidden());
        mockMvc.perform(withToken(post("/api/reports/" + firstReport + "/summary"), client)).andExpect(status().isForbidden());
        mockMvc.perform(withToken(delete("/api/reports/" + firstReport), client)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/reports")).andExpect(status().isUnauthorized());

        // El equipo técnico sí genera
        addProgress(technician, sales, "Terminado", 100);
        generate(technician, "{}").andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.createdBy.name").value("Persona SUPERVISOR"));
    }

    @Test
    @Order(8)
    void unReporteSePuedeBorrar() throws Exception {
        String admin = adminToken();
        mockMvc.perform(withToken(delete("/api/reports/" + firstReport), admin)).andExpect(status().isOk());
        mockMvc.perform(withToken(get("/api/reports/" + firstReport), admin)).andExpect(status().isNotFound());
    }
}

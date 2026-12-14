package com.uai.hackaton_base.modules.ai;

import com.jayway.jsonpath.JsonPath;
import com.uai.hackaton_base.modules.ai.application.tools.RequirementTools;
import com.uai.hackaton_base.support.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Las consultas del asistente sobre requerimientos, llamadas igual que las llamaría la IA:
 * por su nombre y con los argumentos en JSON. No interviene ningún modelo.
 */
@Import(AssistantApiTest.FakeModelConfig.class)
class RequirementToolsTest extends ApiTestSupport {

    @Autowired
    private RequirementTools requirementTools;
    @Autowired
    private JdbcTemplate jdbc;

    private static boolean seeded;
    private static Long adminId;
    private static Integer sales;
    private static Integer stock;
    private static Integer old;

    @BeforeEach
    void seed() throws Exception {
        if (seeded) {
            return;
        }
        seeded = true;
        String admin = adminToken();
        adminId = JsonPath.<Integer>read(mockMvc.perform(withToken(get("/api/auth/me"), admin))
                .andReturn().getResponse().getContentAsString(), "$.data.id").longValue();
        sales = create(admin, "Reporte de ventas por tienda", "HIGH");
        stock = create(admin, "Control de stock", "MEDIUM");
        old = create(admin, "Pedido antiguo sin movimiento", "LOW");
        progress(admin, sales, "Listado de ventas listo", 40);
        progress(admin, sales, "Filtro por vendedor listo", 75);
        progress(admin, stock, "Entregado", 100);
        mockMvc.perform(json(withToken(post("/api/requirements/" + sales + "/risks"), admin), """
                {"description": "La tienda de Arequipa reporta tarde", "level": "HIGH", "mitigation": "Pedir envío en línea"}
                """)).andExpect(status().isOk());
        mockMvc.perform(json(withToken(post("/api/requirements/" + stock + "/close"), admin), """
                {"note": "Conforme"}
                """)).andExpect(status().isOk());
        mockMvc.perform(json(withToken(post("/api/reports"), admin), """
                {"projectId": %d, "name": "Despliegue 1.4"}
                """.formatted(projectId()))).andExpect(status().isCreated());
        // Un requerimiento que lleva un mes sin actividad
        OffsetDateTime monthAgo = OffsetDateTime.now().minusDays(30);
        jdbc.update("update app.requirements set created_at = ?, updated_at = ? where id = ?", monthAgo, monthAgo, old);
    }

    @Test
    void elAsistenteTieneLasSieteConsultas() {
        assertThat(tools()).extracting(tool -> tool.getToolDefinition().name()).containsExactlyInAnyOrder(
                "misProyectos", "resumenDelProyecto", "buscarRequerimientos", "verRequerimiento",
                "avancesPorFecha", "riesgosAbiertos", "ultimosReportes");
    }

    @Test
    void elResumenCuentaPorEstadoYSenalaLoQueNoSeMueve() {
        String result = call("resumenDelProyecto", "{}");
        assertThat(JsonPath.<String>read(result, "$.hoy")).isEqualTo(LocalDate.now(ZoneId.of("America/Lima")).toString());
        assertThat(JsonPath.<Integer>read(result, "$.total")).isEqualTo(3);
        assertThat(JsonPath.<Integer>read(result, "$.pendientes")).isEqualTo(1);
        assertThat(JsonPath.<Integer>read(result, "$.enProgreso")).isEqualTo(1);
        assertThat(JsonPath.<Integer>read(result, "$.cerrados")).isEqualTo(1);
        // Promedio de los abiertos: 75 y 0
        assertThat(JsonPath.<Integer>read(result, "$.avancePromedioDeLosAbiertos")).isEqualTo(38);
        assertThat(JsonPath.<Integer>read(result, "$.riesgosAbiertos")).isEqualTo(1);
        assertThat(JsonPath.<List<String>>read(result, "$.abiertosSinActividadReciente[*].titulo"))
                .containsExactly("Pedido antiguo sin movimiento");
    }

    @Test
    void buscaPorTextoEstadoYPrioridadEnEspanol() {
        String all = call("buscarRequerimientos", "{}");
        assertThat(JsonPath.<Integer>read(all, "$.totalEncontrados")).isEqualTo(3);

        String byText = call("buscarRequerimientos", "{\"texto\": \"ventas\"}");
        assertThat(JsonPath.<List<String>>read(byText, "$.requerimientos[*].codigo")).containsExactly(code(sales));
        assertThat(JsonPath.<Integer>read(byText, "$.requerimientos[0].avance")).isEqualTo(75);
        assertThat(JsonPath.<String>read(byText, "$.requerimientos[0].estado")).isEqualTo("En progreso");
        assertThat(JsonPath.<Integer>read(byText, "$.requerimientos[0].riesgosAbiertos")).isEqualTo(1);

        assertThat(JsonPath.<List<String>>read(call("buscarRequerimientos", "{\"estado\": \"cerrado\"}"), "$.requerimientos[*].titulo"))
                .containsExactly("Control de stock");
        assertThat(JsonPath.<List<String>>read(call("buscarRequerimientos", "{\"estado\": \"en progreso\"}"), "$.requerimientos[*].titulo"))
                .containsExactly("Reporte de ventas por tienda");
        assertThat(JsonPath.<List<String>>read(call("buscarRequerimientos", "{\"prioridad\": \"BAJA\"}"), "$.requerimientos[*].titulo"))
                .containsExactly("Pedido antiguo sin movimiento");

        // Un valor que no existe se explica en vez de fallar
        assertThat(JsonPath.<String>read(call("buscarRequerimientos", "{\"estado\": \"volando\"}"), "$.aviso"))
                .isEqualTo("Estado no reconocido: volando. Usa PENDIENTE, EN_PROGRESO o CERRADO");
        assertThat(JsonPath.<String>read(call("buscarRequerimientos", "{\"desde\": \"14/12/2026\"}"), "$.aviso"))
                .startsWith("Fecha no válida: 14/12/2026");
    }

    @Test
    void elDetalleDeUnRequerimientoTraeAvancesRiesgosYCierre() {
        String detail = call("verRequerimiento", "{\"codigo\": \"" + code(sales).toLowerCase() + "\"}");
        assertThat(JsonPath.<String>read(detail, "$.codigo")).isEqualTo(code(sales));
        assertThat(JsonPath.<String>read(detail, "$.titulo")).isEqualTo("Reporte de ventas por tienda");
        assertThat(JsonPath.<String>read(detail, "$.prioridad")).isEqualTo("Alta");
        assertThat(JsonPath.<Integer>read(detail, "$.avance")).isEqualTo(75);
        assertThat(JsonPath.<String>read(detail, "$.pedidoPor")).isEqualTo("Administrador");
        assertThat(JsonPath.<Integer>read(detail, "$.totalDeAvances")).isEqualTo(2);
        // El más reciente primero
        assertThat(JsonPath.<String>read(detail, "$.ultimosAvances[0].descripcion")).isEqualTo("Filtro por vendedor listo");
        assertThat(JsonPath.<Integer>read(detail, "$.ultimosAvances[0].quedaEn")).isEqualTo(75);
        assertThat(JsonPath.<String>read(detail, "$.riesgos[0].estado")).isEqualTo("Abierto");
        assertThat(JsonPath.<String>read(detail, "$.riesgos[0].nivel")).isEqualTo("Alto");

        // También vale solo el número
        String closed = call("verRequerimiento", "{\"codigo\": \"" + stock + "\"}");
        assertThat(JsonPath.<String>read(closed, "$.estado")).isEqualTo("Cerrado");
        assertThat(JsonPath.<String>read(closed, "$.cerradoPor")).isEqualTo("Administrador");
        assertThat(JsonPath.<String>read(closed, "$.notaDeCierre")).isEqualTo("Conforme");

        assertThat(JsonPath.<String>read(call("verRequerimiento", "{\"codigo\": \"REQ-999\"}"), "$.aviso"))
                .isEqualTo("No existe ningún requerimiento con el código REQ-999 en tus proyectos");
        assertThat(JsonPath.<String>read(call("verRequerimiento", "{\"codigo\": \"el de ventas\"}"), "$.aviso"))
                .contains("no es un código válido");
    }

    @Test
    void losAvancesSePidenPorFechasYPorDefectoSonLosDeLaUltimaSemana() {
        String week = call("avancesPorFecha", "{}");
        LocalDate today = LocalDate.now(ZoneId.of("America/Lima"));
        assertThat(JsonPath.<String>read(week, "$.hoy")).isEqualTo(today.toString());
        assertThat(JsonPath.<String>read(week, "$.desde")).isEqualTo(today.minusDays(6).toString());
        assertThat(JsonPath.<Integer>read(week, "$.totalEncontrados")).isEqualTo(3);
        assertThat(JsonPath.<String>read(week, "$.avances[0].requerimiento")).isEqualTo(code(stock) + " Control de stock");
        assertThat(JsonPath.<String>read(week, "$.avances[0].autor")).isEqualTo("Administrador");

        String past = call("avancesPorFecha", "{\"desde\": \"2026-01-01\", \"hasta\": \"2026-01-31\"}");
        assertThat(JsonPath.<Integer>read(past, "$.totalEncontrados")).isZero();
    }

    @Test
    void losRiesgosAbiertosNoIncluyenLosDeRequerimientosCerrados() {
        String risks = call("riesgosAbiertos", "{}");
        assertThat(JsonPath.<List<String>>read(risks, "$[*].requerimiento")).containsExactly(code(sales) + " Reporte de ventas por tienda");
        assertThat(JsonPath.<String>read(risks, "$[0].nivel")).isEqualTo("Alto");
        assertThat(JsonPath.<String>read(risks, "$[0].planDeMitigacion")).isEqualTo("Pedir envío en línea");
    }

    @Test
    void losUltimosReportesTraenSuPeriodoYSusCifras() {
        String reports = call("ultimosReportes", "{}");
        assertThat(JsonPath.<String>read(reports, "$[0].nombre")).isEqualTo("Despliegue 1.4");
        assertThat(JsonPath.<String>read(reports, "$[0].desde")).isEqualTo("el inicio del proyecto");
        assertThat(JsonPath.<Integer>read(reports, "$[0].avances")).isEqualTo(3);
        assertThat(JsonPath.<Integer>read(reports, "$[0].cerrados")).isEqualTo(1);
        assertThat(JsonPath.<String>read(reports, "$[0].resumenRedactadoPor")).isEqualTo("la IA");
    }

    // ---------------------------------------------------------------- Apoyo

    private ToolCallback[] tools() {
        return ToolCallbacks.from(requirementTools);
    }

    private String call(String name, String arguments) {
        return Arrays.stream(tools()).filter(tool -> tool.getToolDefinition().name().equals(name))
                .findFirst().orElseThrow().call(arguments, new ToolContext(Map.of(RequirementTools.USER_ID, adminId)));
    }

    private static String code(Integer id) {
        return "REQ-%03d".formatted(id);
    }

    private Integer create(String token, String title, String priority) throws Exception {
        String body = mockMvc.perform(json(withToken(post("/api/requirements"), token), """
                        {"projectId": %d, "title": "%s", "description": "Detalle", "priority": "%s"}
                        """.formatted(projectId(), title, priority)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.data.id");
    }

    private void progress(String token, Integer requirementId, String description, int percent) throws Exception {
        mockMvc.perform(multipart("/api/requirements/{id}/progress", requirementId)
                        .param("description", description)
                        .param("percent", String.valueOf(percent))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }
}

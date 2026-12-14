package com.uai.hackaton_base.modules.projects;

import com.jayway.jsonpath.JsonPath;
import com.uai.hackaton_base.modules.ai.application.tools.RequirementTools;
import com.uai.hackaton_base.modules.projects.application.DefaultProjectService;
import com.uai.hackaton_base.support.ApiTestSupport;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Proyectos: cada persona ve solo los suyos, la gerencia ve todos, y borrar un requerimiento es cosa de la gerencia.
 * Hay dos proyectos, BOSS y Tienda Online, cada uno con su cliente y su técnico.
 */
@Import(ProjectAccessTest.FakeModelConfig.class)
class ProjectAccessTest extends ApiTestSupport {

    @TestConfiguration
    static class FakeModelConfig {
        @Bean
        @Primary
        ChatModel fakeChatModel() {
            return prompt -> new ChatResponse(List.of(new Generation(new AssistantMessage("Resumen de prueba."))));
        }
    }

    @Autowired
    private RequirementTools requirementTools;
    @Autowired
    private DefaultProjectService defaultProject;
    @Autowired
    private JdbcTemplate jdbc;

    private static boolean seeded;
    private static Integer boss;
    private static Integer shop;
    private static Integer bossClientId;
    private static Integer bossRequirement;
    private static Integer shopRequirement;

    private String admin;
    private String bossClient;
    private String bossTech;
    private String shopClient;

    @BeforeEach
    void seed() throws Exception {
        admin = adminToken();
        if (!seeded) {
            seeded = true;
            boss = projectNamed("BOSS");
            shop = projectNamed("Tienda Online");
            bossClientId = createUser("cliente@boss.com", "USER");
            addMember(boss, bossClientId);
            addMember(boss, createUser("tecnico@boss.com", "SUPERVISOR"));
            addMember(shop, createUser("cliente@tienda.com", "USER"));
            bossRequirement = createRequirement(loginAndGetToken("cliente@boss.com", "clave123"), boss, "Reporte de ventas de BOSS");
            shopRequirement = createRequirement(loginAndGetToken("cliente@tienda.com", "clave123"), shop, "Carrito de la tienda");
            addProgress(admin, bossRequirement, "Avance de BOSS", 30);
            addProgress(admin, shopRequirement, "Avance de la tienda", 60);
            addRisk(admin, shopRequirement, "Riesgo de la tienda");
        }
        bossClient = loginAndGetToken("cliente@boss.com", "clave123");
        bossTech = loginAndGetToken("tecnico@boss.com", "clave123");
        shopClient = loginAndGetToken("cliente@tienda.com", "clave123");
    }

    // ---------------------------------------------------------------- Proyectos

    @Test
    void cadaPersonaVeSoloSusProyectosYLaGerenciaLosVeTodos() throws Exception {
        mockMvc.perform(withToken(get("/api/projects"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].name", org.hamcrest.Matchers.hasItems("BOSS", "Tienda Online")));
        mockMvc.perform(withToken(get("/api/projects"), bossClient))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].name").value("BOSS"))
                .andExpect(jsonPath("$.data[0].members.length()").value(2));
        mockMvc.perform(withToken(get("/api/projects/" + shop), bossClient)).andExpect(status().isForbidden());
        mockMvc.perform(withToken(get("/api/projects/" + boss), bossClient)).andExpect(status().isOk());
        mockMvc.perform(get("/api/projects")).andExpect(status().isUnauthorized());
    }

    @Test
    void soloLaGerenciaCreaYEditaProyectos() throws Exception {
        String body = """
                {"name": "Proyecto del técnico", "client": "X"}
                """;
        mockMvc.perform(json(withToken(post("/api/projects"), bossTech), body)).andExpect(status().isForbidden());
        mockMvc.perform(json(withToken(post("/api/projects"), bossClient), body)).andExpect(status().isForbidden());
        mockMvc.perform(json(withToken(put("/api/projects/" + boss), bossTech), body)).andExpect(status().isForbidden());

        mockMvc.perform(json(withToken(post("/api/projects"), admin), """
                        {"name": "  boss ", "client": "Otro"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Ya existe un proyecto con ese nombre"));
        mockMvc.perform(json(withToken(post("/api/projects"), admin), """
                        {"name": " "}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.name").value("Escribe el nombre del proyecto"));
    }

    @Test
    void unProyectoArchivadoNoAdmiteRequerimientosNuevos() throws Exception {
        Integer old = projectNamed("Proyecto terminado");
        mockMvc.perform(json(withToken(put("/api/projects/" + old), admin), """
                        {"name": "Proyecto terminado", "archived": true}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ARCHIVED"));
        mockMvc.perform(json(withToken(post("/api/requirements"), admin), """
                        {"projectId": %d, "title": "Tarde", "priority": "LOW"}
                        """.formatted(old)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El proyecto \"Proyecto terminado\" está archivado y no admite requerimientos nuevos"));
    }

    // ---------------------------------------------------------------- Requerimientos por proyecto

    @Test
    void unRequerimientoNecesitaUnProyectoAlQueLaPersonaTengaAcceso() throws Exception {
        mockMvc.perform(json(withToken(post("/api/requirements"), bossClient), """
                        {"title": "Sin proyecto", "priority": "LOW"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Elige un proyecto"));
        mockMvc.perform(json(withToken(post("/api/requirements"), bossClient), """
                        {"projectId": %d, "title": "En proyecto ajeno", "priority": "LOW"}
                        """.formatted(shop)))
                .andExpect(status().isForbidden());
        mockMvc.perform(json(withToken(post("/api/requirements"), bossClient), """
                        {"projectId": 99999, "title": "En proyecto que no existe", "priority": "LOW"}
                        """))
                .andExpect(status().isNotFound());
    }

    @Test
    void laListaElDetalleYElSeguimientoSoloMuestranLosProyectosPropios() throws Exception {
        mockMvc.perform(withToken(get("/api/requirements"), bossClient))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[*].title", org.hamcrest.Matchers.hasItem("Reporte de ventas de BOSS")))
                .andExpect(jsonPath("$.data.content[*].title", org.hamcrest.Matchers.not(org.hamcrest.Matchers.hasItem("Carrito de la tienda"))))
                .andExpect(jsonPath("$.data.content[0].project.name").value("BOSS"));
        mockMvc.perform(withToken(get("/api/requirements").param("projectId", shop.toString()), bossClient))
                .andExpect(status().isForbidden());
        mockMvc.perform(withToken(get("/api/requirements/" + shopRequirement), bossClient)).andExpect(status().isForbidden());
        mockMvc.perform(withToken(get("/api/requirements/" + bossRequirement), bossClient))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.project.name").value("BOSS"));

        // La gerencia ve los dos, y puede quedarse con uno
        mockMvc.perform(withToken(get("/api/requirements"), admin))
                .andExpect(jsonPath("$.data.content[*].title", org.hamcrest.Matchers.hasItems("Reporte de ventas de BOSS", "Carrito de la tienda")));
        mockMvc.perform(withToken(get("/api/requirements").param("projectId", shop.toString()), admin))
                .andExpect(jsonPath("$.data.content[*].project.name", org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.is("Tienda Online"))));

        mockMvc.perform(withToken(get("/api/progress"), bossClient))
                .andExpect(jsonPath("$.data.content[*].projectName", org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.is("BOSS"))));
        mockMvc.perform(withToken(get("/api/progress").param("projectId", shop.toString()), admin))
                .andExpect(jsonPath("$.data.content[*].description", org.hamcrest.Matchers.hasItem("Avance de la tienda")));
    }

    @Test
    void elEquipoTecnicoSoloTrabajaEnSusProyectos() throws Exception {
        mockMvc.perform(multipart("/api/requirements/{id}/progress", shopRequirement)
                        .param("description", "No debería poder").param("percent", "90")
                        .header("Authorization", "Bearer " + bossTech))
                .andExpect(status().isForbidden());
        mockMvc.perform(json(withToken(post("/api/requirements/" + shopRequirement + "/risks"), bossTech), """
                        {"description": "Riesgo ajeno", "level": "LOW"}
                        """))
                .andExpect(status().isForbidden());
        mockMvc.perform(withToken(post("/api/requirements/" + shopRequirement + "/close"), bossTech)).andExpect(status().isForbidden());
        Integer shopRisk = JsonPath.read(mockMvc.perform(withToken(get("/api/requirements/" + shopRequirement), admin))
                .andReturn().getResponse().getContentAsString(), "$.data.risks[0].id");
        mockMvc.perform(withToken(put("/api/risks/" + shopRisk + "/mitigate"), bossTech)).andExpect(status().isForbidden());

        // En su proyecto sí
        mockMvc.perform(multipart("/api/requirements/{id}/progress", bossRequirement)
                        .param("description", "Avance del técnico de BOSS").param("percent", "45")
                        .header("Authorization", "Bearer " + bossTech))
                .andExpect(status().isOk());
    }

    @Test
    void lasCifrasSeCalculanPorProyecto() throws Exception {
        mockMvc.perform(withToken(get("/api/requirements/overview").param("projectId", shop.toString()), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.project.name").value("Tienda Online"))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.inProgress").value(1))
                .andExpect(jsonPath("$.data.averageProgressOfOpen").value(60))
                .andExpect(jsonPath("$.data.openRisks").value(1));
        mockMvc.perform(withToken(get("/api/requirements/overview/projects"), bossClient))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].project.name").value("BOSS"));
        mockMvc.perform(withToken(get("/api/requirements/overview").param("projectId", shop.toString()), bossClient))
                .andExpect(status().isForbidden());
    }

    @Test
    void elExcelSoloTraeLosProyectosDeQuienLoDescarga() throws Exception {
        byte[] bytes = mockMvc.perform(withToken(get("/api/requirements/export"), bossClient))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet requirements = workbook.getSheet("Requerimientos");
            assertThat(column(requirements, 1)).contains("Reporte de ventas de BOSS").doesNotContain("Carrito de la tienda");
            assertThat(requirements.getRow(0).getCell(14).getStringCellValue()).isEqualTo("Proyecto");
            assertThat(column(requirements, 14)).containsOnly("BOSS");
            assertThat(column(workbook.getSheet("Avances"), 4)).doesNotContain("Avance de la tienda");
            assertThat(workbook.getSheet("Riesgos").getLastRowNum()).isZero();
        }
        mockMvc.perform(withToken(get("/api/requirements/export").param("projectId", shop.toString()), bossClient))
                .andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------- Reportes por proyecto

    @Test
    void cadaProyectoLlevaSusPropiosReportes() throws Exception {
        mockMvc.perform(json(withToken(post("/api/reports"), admin), "{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Elige un proyecto"));

        String report = mockMvc.perform(json(withToken(post("/api/reports"), bossTech), """
                        {"projectId": %d, "name": "Despliegue de BOSS"}
                        """.formatted(boss)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.project.name").value("BOSS"))
                .andExpect(jsonPath("$.data.progress[*].title", org.hamcrest.Matchers.hasItem("Reporte de ventas de BOSS")))
                .andExpect(jsonPath("$.data.progress[*].title", org.hamcrest.Matchers.not(org.hamcrest.Matchers.hasItem("Carrito de la tienda"))))
                .andExpect(jsonPath("$.data.openRisks.length()").value(0))
                .andReturn().getResponse().getContentAsString();
        Integer reportId = JsonPath.read(report, "$.data.id");

        // El reporte de BOSS no "gasta" la actividad de la tienda: su primer reporte sigue cubriendo todo
        mockMvc.perform(withToken(get("/api/reports/preview").param("projectId", shop.toString()), admin))
                .andExpect(jsonPath("$.data.hasActivity").value(true))
                .andExpect(jsonPath("$.data.periodStart").doesNotExist())
                .andExpect(jsonPath("$.data.stats.updates").value(1));
        mockMvc.perform(withToken(get("/api/reports/preview").param("projectId", boss.toString()), admin))
                .andExpect(jsonPath("$.data.periodStart").exists());

        // Solo lo ve el equipo que puede ver el proyecto. Los clientes no ven reportes: hablan de todos los requerimientos.
        mockMvc.perform(withToken(get("/api/reports/" + reportId), bossTech)).andExpect(status().isOk());
        mockMvc.perform(withToken(get("/api/reports"), bossTech))
                .andExpect(jsonPath("$.data.content[0].project.name").value("BOSS"));
        mockMvc.perform(withToken(get("/api/reports/" + reportId), bossClient)).andExpect(status().isForbidden());
        mockMvc.perform(withToken(get("/api/reports/" + reportId), shopClient)).andExpect(status().isForbidden());
        mockMvc.perform(withToken(get("/api/reports"), shopClient)).andExpect(status().isForbidden());
        mockMvc.perform(json(withToken(post("/api/reports"), bossTech), """
                        {"projectId": %d}
                        """.formatted(shop)))
                .andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------- Asistente

    @Test
    void elAsistenteSoloVeLosProyectosDeQuienPregunta() {
        ToolContext asBossClient = new ToolContext(Map.of(RequirementTools.USER_ID, bossClientId.longValue()));

        String projects = call("misProyectos", "{}", asBossClient);
        assertThat(JsonPath.<List<String>>read(projects, "$[*].nombre")).containsExactly("BOSS");

        String found = call("buscarRequerimientos", "{}", asBossClient);
        assertThat(JsonPath.<List<String>>read(found, "$.requerimientos[*].proyecto")).isNotEmpty().containsOnly("BOSS");

        // Un requerimiento de otro proyecto se responde igual que si no existiera
        String foreign = call("verRequerimiento", "{\"codigo\": \"REQ-%03d\"}".formatted(shopRequirement), asBossClient);
        assertThat(JsonPath.<String>read(foreign, "$.aviso")).contains("No existe ningún requerimiento").contains("en tus proyectos");

        assertThat(JsonPath.<List<Object>>read(call("riesgosAbiertos", "{}", asBossClient), "$")).isEmpty();
        assertThat(JsonPath.<String>read(call("resumenDelProyecto", "{\"proyecto\": \"Tienda\"}", asBossClient), "$.aviso"))
                .isEqualTo("No tienes ningún proyecto llamado \"Tienda\". Tus proyectos: BOSS");
        assertThat(JsonPath.<String>read(call("resumenDelProyecto", "{\"proyecto\": \"boss\"}", asBossClient), "$.proyecto")).isEqualTo("BOSS");

        // Si la cuenta de quien pregunta ya no existe, no se responde nada
        ToolContext asNobody = new ToolContext(Map.of(RequirementTools.USER_ID, 999_999L));
        assertThat(JsonPath.<String>read(call("misProyectos", "{}", asNobody), "$.aviso")).isEqualTo("La cuenta ya no está activa");
        assertThat(JsonPath.<String>read(call("buscarRequerimientos", "{}", asNobody), "$.aviso")).isEqualTo("La cuenta ya no está activa");
        assertThat(JsonPath.<String>read(call("verRequerimiento", "{\"codigo\": \"REQ-001\"}", asNobody), "$.aviso"))
                .contains("No existe ningún requerimiento");
    }

    // ---------------------------------------------------------------- Borrado

    @Test
    void soloLaGerenciaBorraUnRequerimientoYSeVaConTodoLoSuyo() throws Exception {
        Integer id = createRequirement(bossClient, boss, "Registrado por error");
        String withFile = mockMvc.perform(multipart("/api/requirements/{id}/progress", id)
                        .file(new MockMultipartFile("files", "captura.png", "image/png", "imagen".getBytes(StandardCharsets.UTF_8)))
                        .param("description", "Avance con evidencia").param("percent", "10")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String fileUrl = JsonPath.read(withFile, "$.data.updates[0].evidences[0].url");
        addRisk(admin, id, "Riesgo del requerimiento que se borra");
        mockMvc.perform(get(fileUrl)).andExpect(status().isOk());

        mockMvc.perform(withToken(delete("/api/requirements/" + id), bossClient)).andExpect(status().isForbidden());
        mockMvc.perform(withToken(delete("/api/requirements/" + id), bossTech)).andExpect(status().isForbidden());
        mockMvc.perform(withToken(get("/api/requirements/" + id), admin)).andExpect(status().isOk());

        mockMvc.perform(withToken(delete("/api/requirements/" + id), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Requerimiento eliminado"));

        mockMvc.perform(withToken(get("/api/requirements/" + id), admin)).andExpect(status().isNotFound());
        mockMvc.perform(get(fileUrl)).andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("select count(*) from app.progress_updates where requirement_id = ?", Long.class, id)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from app.risks where requirement_id = ?", Long.class, id)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from app.evidence_contents c where not exists (select 1 from app.evidences e where e.id = c.id)", Long.class)).isZero();
        mockMvc.perform(withToken(delete("/api/requirements/" + id), admin)).andExpect(status().isNotFound());

        // Los demás requerimientos del proyecto siguen intactos
        mockMvc.perform(withToken(get("/api/requirements/" + bossRequirement), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.updates.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
    }

    // ---------------------------------------------------------------- Datos anteriores a los proyectos

    @Test
    void loRegistradoAntesDeLosProyectosPasaAlProyectoPorDefecto() throws Exception {
        Integer orphan = createRequirement(admin, shop, "Requerimiento antiguo sin proyecto");
        jdbc.update("update app.requirements set project_id = null where id = ?", orphan);

        defaultProject.run();

        String projects = mockMvc.perform(withToken(get("/api/projects"), admin)).andReturn().getResponse().getContentAsString();
        assertThat(JsonPath.<List<String>>read(projects, "$.data[*].name")).contains("BOSS").doesNotContain("General");
        mockMvc.perform(withToken(get("/api/requirements/" + orphan), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.project.name").value("BOSS"));
        // El equipo de BOSS lo ve
        mockMvc.perform(withToken(get("/api/requirements/" + orphan), bossTech)).andExpect(status().isOk());

        // Sin nada pendiente, volver a ejecutarlo no cambia nada
        defaultProject.run();
        assertThat(JsonPath.<List<String>>read(mockMvc.perform(withToken(get("/api/projects"), admin))
                .andReturn().getResponse().getContentAsString(), "$.data[?(@.name=='BOSS')].name")).hasSize(1);
    }

    // ---------------------------------------------------------------- Apoyo

    private Integer createRequirement(String token, Integer projectId, String title) throws Exception {
        String body = mockMvc.perform(json(withToken(post("/api/requirements"), token), """
                        {"projectId": %d, "title": "%s", "description": "Detalle", "priority": "HIGH"}
                        """.formatted(projectId, title)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.data.id");
    }

    private void addProgress(String token, Integer requirementId, String description, int percent) throws Exception {
        mockMvc.perform(multipart("/api/requirements/{id}/progress", requirementId)
                        .param("description", description).param("percent", String.valueOf(percent))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    private void addRisk(String token, Integer requirementId, String description) throws Exception {
        mockMvc.perform(json(withToken(post("/api/requirements/" + requirementId + "/risks"), token), """
                        {"description": "%s", "level": "HIGH"}
                        """.formatted(description)))
                .andExpect(status().isOk());
    }

    private String call(String name, String arguments, ToolContext context) {
        return Arrays.stream(ToolCallbacks.from(requirementTools)).filter(tool -> tool.getToolDefinition().name().equals(name))
                .findFirst().orElseThrow().call(arguments, context);
    }

    private static List<String> column(Sheet sheet, int index) {
        List<String> values = new ArrayList<>();
        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            values.add(sheet.getRow(i).getCell(index).getStringCellValue());
        }
        return values;
    }
}

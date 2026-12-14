package com.uai.hackaton_base.modules.requirements;

import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Cada cliente ve solo los requerimientos que registró. La gerencia y el equipo técnico los ven todos. */
class ClientScopeTest extends RequirementTestSupport {

    @Test
    void unClienteSoloVeLoSuyoYElEquipoLoVeTodo() throws Exception {
        String admin = adminToken();
        Integer project = projectNamed("Proyecto con dos clientes");
        String ana = memberOf(project, "ana.cliente@example.com", "USER");
        String beto = memberOf(project, "beto.cliente@example.com", "USER");
        String tech = memberOf(project, "tecnico.alcance@example.com", "SUPERVISOR");

        Integer deAna = create(ana, project, "Pedido de Ana");
        Integer deBeto = create(beto, project, "Pedido de Beto");
        Integer delEquipo = create(admin, project, "Registrado por la gerencia");
        addProgress(admin, deAna, "Avance para Ana", "30").andExpect(status().isOk());
        addProgress(admin, deBeto, "Avance para Beto", "60").andExpect(status().isOk());
        addRisk(admin, deBeto, "Riesgo del pedido de Beto").andExpect(status().isOk());
        String p = project.toString();

        // Lista, detalle, seguimiento y resumen de Ana: solo su requerimiento
        mockMvc.perform(withToken(get("/api/requirements").param("projectId", p), ana))
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(deAna));
        mockMvc.perform(withToken(get("/api/requirements/" + deAna), ana)).andExpect(status().isOk());
        mockMvc.perform(withToken(get("/api/requirements/" + deBeto), ana)).andExpect(status().isForbidden());
        mockMvc.perform(withToken(get("/api/requirements/" + delEquipo), ana)).andExpect(status().isForbidden());
        mockMvc.perform(withToken(get("/api/progress").param("projectId", p), ana))
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].description").value("Avance para Ana"));
        mockMvc.perform(withToken(get("/api/requirements/overview").param("projectId", p), ana))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.openRisks").value(0))
                .andExpect(jsonPath("$.data.averageProgressOfOpen").value(30));
        // Buscar por el código o el título de uno ajeno no lo descubre
        mockMvc.perform(withToken(get("/api/requirements").param("search", "Pedido de Beto"), ana))
                .andExpect(jsonPath("$.data.content.length()").value(0));

        // Tampoco puede tocar lo ajeno
        mockMvc.perform(json(withToken(put("/api/requirements/" + deBeto), ana), """
                {"projectId": %s, "title": "Cambiado por Ana", "description": "x", "priority": "LOW"}
                """.formatted(p))).andExpect(status().isForbidden());
        mockMvc.perform(withToken(post("/api/requirements/" + deBeto + "/close"), admin)).andExpect(status().isOk());
        mockMvc.perform(withToken(post("/api/requirements/" + deBeto + "/approve"), ana)).andExpect(status().isForbidden());
        // ...y Beto sí da la conformidad a lo suyo
        mockMvc.perform(withToken(post("/api/requirements/" + deBeto + "/approve"), beto)).andExpect(status().isOk());

        // El Excel de Ana trae solo su requerimiento y su avance
        byte[] excel = mockMvc.perform(withToken(get("/api/requirements/export").param("projectId", p), ana))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(excel))) {
            Sheet requirements = workbook.getSheet("Requerimientos");
            assertThat(requirements.getLastRowNum()).isEqualTo(1);
            assertThat(requirements.getRow(1).getCell(1).getStringCellValue()).isEqualTo("Pedido de Ana");
            assertThat(workbook.getSheet("Avances").getLastRowNum()).isEqualTo(1);
            assertThat(workbook.getSheet("Riesgos").getLastRowNum()).isZero();
        }

        // El equipo técnico y la gerencia ven los tres
        for (String token : new String[]{tech, admin}) {
            mockMvc.perform(withToken(get("/api/requirements").param("projectId", p), token))
                    .andExpect(jsonPath("$.data.content.length()").value(3));
            mockMvc.perform(withToken(get("/api/requirements/" + deBeto), token)).andExpect(status().isOk());
            mockMvc.perform(withToken(get("/api/requirements/overview").param("projectId", p), token))
                    .andExpect(jsonPath("$.data.total").value(3));
            mockMvc.perform(withToken(get("/api/progress").param("projectId", p), token))
                    .andExpect(jsonPath("$.data.content.length()").value(2));
        }
    }

    @Test
    void losReportesDeAvanceSonSoloParaElEquipo() throws Exception {
        String admin = adminToken();
        Integer project = projectNamed("Proyecto con reportes internos");
        String client = memberOf(project, "cliente.sin.reportes@example.com", "USER");
        String tech = memberOf(project, "tecnico.con.reportes@example.com", "SUPERVISOR");
        Integer id = create(client, project, "Pedido con avance");
        addProgress(admin, id, "Avance", "40").andExpect(status().isOk());
        String created = mockMvc.perform(json(withToken(post("/api/reports"), admin), """
                        {"projectId": %d, "name": "Despliegue interno"}
                        """.formatted(project)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Integer reportId = com.jayway.jsonpath.JsonPath.read(created, "$.data.id");

        // Un reporte habla de todos los requerimientos del proyecto: un cliente no lo ve
        mockMvc.perform(withToken(get("/api/reports"), client)).andExpect(status().isForbidden());
        mockMvc.perform(withToken(get("/api/reports/" + reportId), client)).andExpect(status().isForbidden());
        mockMvc.perform(withToken(get("/api/reports").param("projectId", project.toString()), tech))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1));
        mockMvc.perform(withToken(get("/api/reports/" + reportId), tech)).andExpect(status().isOk());
    }

    private String memberOf(Integer project, String email, String role) throws Exception {
        addMember(project, createUser(email, role));
        return loginAndGetToken(email, "clave123");
    }

    private Integer create(String token, Integer project, String title) throws Exception {
        String body = mockMvc.perform(json(withToken(post("/api/requirements"), token), """
                        {"projectId": %d, "title": "%s", "description": "Detalle", "priority": "MEDIUM"}
                        """.formatted(project, title)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return com.jayway.jsonpath.JsonPath.read(body, "$.data.id");
    }
}

package com.uai.hackaton_base.modules.requirements;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.OffsetDateTime;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** El tablero: indicadores calculados con los datos reales, limitados a lo que puede ver cada persona. */
class DashboardTest extends RequirementTestSupport {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void elTableroCalculaLosIndicadoresConLoQueVeCadaPersona() throws Exception {
        String admin = adminToken();
        Integer project = projectNamed("Proyecto del tablero");
        String ana = memberOf(project, "ana.tablero@example.com", "USER");
        String beto = memberOf(project, "beto.tablero@example.com", "USER");
        // El técnico solo es miembro de este proyecto: su tablero cuenta exactamente lo de aquí
        String tech = memberOf(project, "tecnico.tablero@example.com", "SUPERVISOR");

        // Ana: uno conforme (cerrado en 4 días, conformidad 2 días después), uno que espera su conformidad y uno pendiente
        Integer conforme = create(ana, project, "Tablero: conforme");
        addProgress(tech, conforme, "Hecho", "100").andExpect(status().isOk());
        close(tech, conforme);
        mockMvc.perform(withToken(post("/api/requirements/" + conforme + "/approve"), ana)).andExpect(status().isOk());
        jdbc.update("update app.requirements set created_at = ?, closed_at = ?, approved_at = ? where id = ?",
                at(-10), at(-6), at(-4), conforme);
        Integer espera = create(ana, project, "Tablero: espera conformidad");
        addProgress(tech, espera, "Hecho", "100").andExpect(status().isOk());
        close(tech, espera);
        Integer pendiente = create(ana, project, "Tablero: pendiente");

        // Beto: uno en progreso con un riesgo alto, uno devuelto por él y uno sin actividad desde hace 9 días
        Integer conRiesgo = create(beto, project, "Tablero: con riesgo");
        addProgress(tech, conRiesgo, "A medias", "40").andExpect(status().isOk());
        addRisk(tech, conRiesgo, "Riesgo alto del tablero").andExpect(status().isOk());
        Integer devuelto = create(beto, project, "Tablero: devuelto");
        addProgress(tech, devuelto, "Hecho", "100").andExpect(status().isOk());
        close(tech, devuelto);
        mockMvc.perform(json(withToken(post("/api/requirements/" + devuelto + "/return"), beto), """
                {"reason": "Falta el filtro por tienda"}
                """)).andExpect(status().isOk());
        Integer parado = create(beto, project, "Tablero: parado");
        addProgress(tech, parado, "Empezado", "20").andExpect(status().isOk());
        jdbc.update("update app.requirements set updated_at = ? where id = ?", at(-9), parado);
        jdbc.update("update app.progress_updates set created_at = ? where requirement_id = ?", at(-9), parado);

        // ---- Equipo técnico: los seis requerimientos del proyecto
        mockMvc.perform(withToken(get("/api/dashboard"), tech))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(6))
                .andExpect(jsonPath("$.data.pending").value(1))
                .andExpect(jsonPath("$.data.inProgress").value(3))
                .andExpect(jsonPath("$.data.awaitingApproval").value(1))
                .andExpect(jsonPath("$.data.approved").value(1))
                // Abiertos: pendiente 0, con riesgo 40, devuelto 100, parado 20 -> promedio 40
                .andExpect(jsonPath("$.data.averageProgressOfOpen").value(40))
                .andExpect(jsonPath("$.data.openRisks").value(1))
                .andExpect(jsonPath("$.data.highRisks").value(1))
                .andExpect(jsonPath("$.data.stale").value(1))
                .andExpect(jsonPath("$.data.returned").value(1))
                // Dos cerrados: uno tardó 4 días y el otro se cerró el mismo día
                .andExpect(jsonPath("$.data.averageDaysToClose").value(2.0))
                .andExpect(jsonPath("$.data.averageDaysToApprove").value(2.0))
                // Dos respuestas del cliente: una conformidad y una devolución
                .andExpect(jsonPath("$.data.returnRate").value(50))
                // Cuatro avances de hoy; el del requerimiento parado es de hace 9 días
                .andExpect(jsonPath("$.data.updatesLast7Days").value(4))
                .andExpect(jsonPath("$.data.updatesPrevious7Days").value(1))
                .andExpect(jsonPath("$.data.activity", hasSize(14)))
                .andExpect(jsonPath("$.data.activity[13].updates").value(4))
                .andExpect(jsonPath("$.data.team[0].name").value("Persona SUPERVISOR"))
                .andExpect(jsonPath("$.data.team[0].updates").value(5))
                .andExpect(jsonPath("$.data.attention[*].type",
                        org.hamcrest.Matchers.contains("RETURNED", "HIGH_RISK", "AWAITING_APPROVAL", "STALE", "NOT_STARTED")))
                .andExpect(jsonPath("$.data.attention[0].title").value("Tablero: devuelto"))
                .andExpect(jsonPath("$.data.attention[0].detail").value("Falta el filtro por tienda"))
                .andExpect(jsonPath("$.data.attention[1].detail").value("Riesgo alto del tablero"));

        // ---- Ana (cliente): solo sus tres requerimientos, sin datos del equipo
        mockMvc.perform(withToken(get("/api/dashboard"), ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(3))
                .andExpect(jsonPath("$.data.pending").value(1))
                .andExpect(jsonPath("$.data.inProgress").value(0))
                .andExpect(jsonPath("$.data.awaitingApproval").value(1))
                .andExpect(jsonPath("$.data.approved").value(1))
                .andExpect(jsonPath("$.data.openRisks").value(0))
                .andExpect(jsonPath("$.data.returned").value(0))
                .andExpect(jsonPath("$.data.team", hasSize(0)))
                .andExpect(jsonPath("$.data.attention[*].title", hasItem("Tablero: espera conformidad")))
                .andExpect(jsonPath("$.data.attention[*].title", not(hasItem("Tablero: devuelto"))))
                .andExpect(jsonPath("$.data.attention[*].title", not(hasItem("Tablero: con riesgo"))));

        // ---- Gerencia: ve al menos lo de este proyecto; sin sesión no hay tablero
        String body = mockMvc.perform(withToken(get("/api/dashboard"), admin))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        org.assertj.core.api.Assertions.assertThat(JsonPath.<Integer>read(body, "$.data.total")).isGreaterThanOrEqualTo(6);
        mockMvc.perform(get("/api/dashboard")).andExpect(status().isUnauthorized());
    }

    @Test
    void unTableroSinDatosNoFalla() throws Exception {
        Integer project = projectNamed("Proyecto vacío del tablero");
        String client = memberOf(project, "cliente.sin.nada@example.com", "USER");

        mockMvc.perform(withToken(get("/api/dashboard"), client))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0))
                .andExpect(jsonPath("$.data.averageProgressOfOpen").value(0))
                .andExpect(jsonPath("$.data.averageDaysToClose").doesNotExist())
                .andExpect(jsonPath("$.data.returnRate").doesNotExist())
                .andExpect(jsonPath("$.data.activity", hasSize(14)))
                .andExpect(jsonPath("$.data.attention", hasSize(0)));
    }

    private static OffsetDateTime at(int daysFromNow) {
        return OffsetDateTime.now().plusDays(daysFromNow);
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
        return JsonPath.read(body, "$.data.id");
    }

    private void close(String token, Integer id) throws Exception {
        mockMvc.perform(withToken(post("/api/requirements/" + id + "/close"), token)).andExpect(status().isOk());
    }
}

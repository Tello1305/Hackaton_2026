package com.uai.hackaton_base.modules.requirements;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** La gerencia puede borrar avances y riesgos sueltos registrados por error. */
class HistoryCleanupTest extends RequirementTestSupport {

    private static final byte[] PNG = "contenido-de-una-imagen".getBytes(StandardCharsets.UTF_8);

    @Test
    void alBorrarUnAvanceElRequerimientoVuelveAlPorcentajeAnterior() throws Exception {
        String admin = adminToken();
        Integer id = createRequirement(admin, "Avances que se corrigen");
        addProgress(admin, id, "Primer avance", "30").andExpect(status().isOk());
        String body = addProgress(admin, id, "Avance registrado por error", "90", file("captura.png", "image/png", PNG))
                .andExpect(jsonPath("$.data.progress").value(90))
                .andReturn().getResponse().getContentAsString();
        Integer wrongUpdate = first(body, "$.data.updates[?(@.percent==90)].id");
        String evidenceUrl = first(body, "$.data.updates[?(@.percent==90)].evidences[0].url");
        mockMvc.perform(get(evidenceUrl)).andExpect(status().isOk());

        mockMvc.perform(withToken(delete("/api/progress/" + wrongUpdate), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.progress").value(30))
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.data.updates.length()").value(1))
                .andExpect(jsonPath("$.data.updates[0].description").value("Primer avance"));
        // Su evidencia se va con él
        mockMvc.perform(get(evidenceUrl)).andExpect(status().isNotFound());
        mockMvc.perform(withToken(delete("/api/progress/" + wrongUpdate), admin)).andExpect(status().isNotFound());

        // Sin avances, el requerimiento vuelve a estar pendiente y en 0
        Integer firstUpdate = first(body, "$.data.updates[?(@.percent==30)].id");
        mockMvc.perform(withToken(delete("/api/progress/" + firstUpdate), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.progress").value(0))
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.updates.length()").value(0));
    }

    @Test
    void alBorrarUnRiesgoDejaDeContarComoAbierto() throws Exception {
        String admin = adminToken();
        Integer id = createRequirement(admin, "Riesgo registrado por error");
        String body = addRisk(admin, id, "Riesgo que no era").andReturn().getResponse().getContentAsString();
        Integer riskId = JsonPath.read(body, "$.data.risks[0].id");

        mockMvc.perform(withToken(delete("/api/risks/" + riskId), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.risks.length()").value(0));
        mockMvc.perform(withToken(get("/api/requirements").param("search", "Riesgo registrado por error"), admin))
                .andExpect(jsonPath("$.data.content[0].openRisks").value(0));
        mockMvc.perform(withToken(delete("/api/risks/" + riskId), admin)).andExpect(status().isNotFound());
    }

    @Test
    void soloLaGerenciaBorraAvancesYRiesgos() throws Exception {
        String admin = adminToken();
        Integer id = createRequirement(admin, "Historial protegido");
        String body = addProgress(admin, id, "Avance", "10").andReturn().getResponse().getContentAsString();
        Integer updateId = JsonPath.read(body, "$.data.updates[0].id");
        Integer riskId = JsonPath.read(addRisk(admin, id, "Riesgo").andReturn().getResponse().getContentAsString(), "$.data.risks[0].id");

        String tech = tokenFor("tecnico.borrado@example.com", "SUPERVISOR");
        String client = tokenFor("cliente.borrado@example.com", "USER");
        for (String token : List.of(tech, client)) {
            mockMvc.perform(withToken(delete("/api/progress/" + updateId), token)).andExpect(status().isForbidden());
            mockMvc.perform(withToken(delete("/api/risks/" + riskId), token)).andExpect(status().isForbidden());
        }
        mockMvc.perform(delete("/api/progress/" + updateId)).andExpect(status().isUnauthorized());

        mockMvc.perform(withToken(get("/api/requirements/" + id), admin))
                .andExpect(jsonPath("$.data.updates.length()").value(1))
                .andExpect(jsonPath("$.data.risks.length()").value(1));
    }

    @Test
    void elHistorialDeUnRequerimientoCerradoNoSeToca() throws Exception {
        String admin = adminToken();
        Integer id = createRequirement(admin, "Cerrado con historial");
        String body = addProgress(admin, id, "Avance final", "100").andReturn().getResponse().getContentAsString();
        Integer updateId = JsonPath.read(body, "$.data.updates[0].id");
        Integer riskId = JsonPath.read(addRisk(admin, id, "Riesgo").andReturn().getResponse().getContentAsString(), "$.data.risks[0].id");
        mockMvc.perform(json(withToken(post("/api/requirements/" + id + "/close"), admin), """
                {"note": "Entregado"}
                """)).andExpect(status().isOk());

        mockMvc.perform(withToken(delete("/api/progress/" + updateId), admin)).andExpect(status().isBadRequest());
        mockMvc.perform(withToken(delete("/api/risks/" + riskId), admin)).andExpect(status().isBadRequest());
        mockMvc.perform(withToken(get("/api/requirements/" + id), admin))
                .andExpect(jsonPath("$.data.status").value("CLOSED"))
                .andExpect(jsonPath("$.data.updates.length()").value(1))
                .andExpect(jsonPath("$.data.risks.length()").value(1));
    }

    private static <T> T first(String body, String path) {
        List<T> matches = JsonPath.read(body, path);
        return matches.get(0);
    }
}

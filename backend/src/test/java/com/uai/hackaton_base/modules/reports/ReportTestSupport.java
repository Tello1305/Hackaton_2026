package com.uai.hackaton_base.modules.reports;

import com.jayway.jsonpath.JsonPath;
import com.uai.hackaton_base.support.ApiTestSupport;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Atajos para las pruebas de reportes. */
abstract class ReportTestSupport extends ApiTestSupport {

    protected String tokenFor(String email, String role) throws Exception {
        mockMvc.perform(json(withToken(post("/api/users"), adminToken()), """
                        {"name": "Persona %s", "email": "%s", "password": "clave123", "role": "%s"}
                        """.formatted(role, email, role)))
                .andExpect(status().isCreated());
        return loginAndGetToken(email, "clave123");
    }

    protected Integer createRequirement(String token, String title) throws Exception {
        String body = mockMvc.perform(json(withToken(post("/api/requirements"), token), """
                        {"title": "%s", "description": "Detalle", "priority": "HIGH"}
                        """.formatted(title)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.data.id");
    }

    protected void addProgress(String token, Integer requirementId, String description, int percent) throws Exception {
        mockMvc.perform(multipart("/api/requirements/{id}/progress", requirementId)
                        .param("description", description)
                        .param("percent", String.valueOf(percent))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    protected Integer addRisk(String token, Integer requirementId, String description) throws Exception {
        String body = mockMvc.perform(json(withToken(post("/api/requirements/" + requirementId + "/risks"), token), """
                        {"description": "%s", "level": "HIGH", "mitigation": "Plan inicial"}
                        """.formatted(description)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.data.risks[0].id");
    }

    protected ResultActions generate(String token, String body) throws Exception {
        return mockMvc.perform(json(withToken(post("/api/reports"), token), body));
    }
}

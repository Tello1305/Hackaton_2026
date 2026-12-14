package com.uai.hackaton_base.modules.reports;

import com.jayway.jsonpath.JsonPath;
import com.uai.hackaton_base.support.ApiTestSupport;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Atajos para las pruebas de reportes. */
abstract class ReportTestSupport extends ApiTestSupport {

    protected Integer createRequirement(String token, String title) throws Exception {
        String body = mockMvc.perform(json(withToken(post("/api/requirements"), token), """
                        {"projectId": %d, "title": "%s", "description": "Detalle", "priority": "HIGH"}
                        """.formatted(projectId(), title)))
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

    /** Genera un reporte del proyecto de pruebas. "body" son los demás datos, por ejemplo {} o {"name": "..."}. */
    protected ResultActions generate(String token, String body) throws Exception {
        String project = "\"projectId\": " + projectId();
        String withProject = body.trim().equals("{}") ? "{" + project + "}" : body.replaceFirst("\\{", "{" + project + ", ");
        return mockMvc.perform(json(withToken(post("/api/reports"), token), withProject));
    }
}

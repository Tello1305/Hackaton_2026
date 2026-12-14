package com.uai.hackaton_base.modules.requirements;

import com.jayway.jsonpath.JsonPath;
import com.uai.hackaton_base.support.ApiTestSupport;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Atajos para las pruebas de requerimientos: crear personas, requerimientos, avances y riesgos. */
abstract class RequirementTestSupport extends ApiTestSupport {

    protected Integer createRequirement(String token, String title) throws Exception {
        MvcResult result = mockMvc.perform(json(withToken(post("/api/requirements"), token), """
                        {"projectId": %d, "title": "%s", "description": "Detalle de %s", "priority": "HIGH"}
                        """.formatted(projectId(), title, title)))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.id");
    }

    protected ResultActions addProgress(String token, Integer requirementId, String description, String percent,
                                        MockMultipartFile... files) throws Exception {
        MockMultipartHttpServletRequestBuilder request = multipart("/api/requirements/{id}/progress", requirementId);
        for (MockMultipartFile file : files) {
            request.file(file);
        }
        if (description != null) {
            request.param("description", description);
        }
        if (percent != null) {
            request.param("percent", percent);
        }
        return mockMvc.perform(request.header("Authorization", "Bearer " + token));
    }

    protected ResultActions addRisk(String token, Integer requirementId, String description) throws Exception {
        return mockMvc.perform(json(withToken(post("/api/requirements/" + requirementId + "/risks"), token), """
                {"description": "%s", "level": "HIGH", "mitigation": "Plan inicial"}
                """.formatted(description)));
    }

    protected static MockMultipartFile file(String name, String contentType, byte[] content) {
        return new MockMultipartFile("files", name, contentType, content);
    }
}

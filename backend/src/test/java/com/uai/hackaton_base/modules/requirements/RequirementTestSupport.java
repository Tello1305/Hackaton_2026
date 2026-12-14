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

    /** Crea un usuario con el rol indicado (USER = cliente, SUPERVISOR = equipo técnico) y devuelve su token. */
    protected String tokenFor(String email, String role) throws Exception {
        mockMvc.perform(json(withToken(post("/api/users"), adminToken()), """
                        {"name": "Persona %s", "email": "%s", "password": "clave123", "role": "%s"}
                        """.formatted(role, email, role)))
                .andExpect(status().isCreated());
        return loginAndGetToken(email, "clave123");
    }

    protected Integer createRequirement(String token, String title) throws Exception {
        MvcResult result = mockMvc.perform(json(withToken(post("/api/requirements"), token), """
                        {"title": "%s", "description": "Detalle de %s", "priority": "HIGH"}
                        """.formatted(title, title)))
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

package com.uai.hackaton_base.modules.requirements;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

/**
 * El cliente adjunta imágenes o videos a su pedido (el "antes"), y el equipo puede poner como evidencia
 * de un avance el enlace a una imagen o video que ya está en internet.
 */
class AttachmentsAndLinksTest extends RequirementTestSupport {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 1, 2, 3};

    @Test
    void elClienteAdjuntaElAntesASuPedido() throws Exception {
        String admin = adminToken();
        Integer project = projectNamed("Proyecto con adjuntos");
        String ana = memberOf(project, "ana.adjuntos@example.com", "USER");
        String beto = memberOf(project, "beto.adjuntos@example.com", "USER");
        Integer pedido = create(ana, project, "La pantalla de ventas sale en blanco");

        String body = attach(ana, pedido, file("antes-1.png", "image/png", PNG), file("antes-2.mp4", "video/mp4", new byte[]{4, 5}))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.attachments.length()").value(2))
                .andExpect(jsonPath("$.data.attachments[0].fileName").value("antes-1.png"))
                .andExpect(jsonPath("$.data.attachments[0].external").value(false))
                .andExpect(jsonPath("$.data.attachments[1].video").value(true))
                // Un adjunto del pedido no es un avance: el requerimiento sigue igual
                .andExpect(jsonPath("$.data.updates.length()").value(0))
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        String url = JsonPath.read(body, "$.data.attachments[0].url");
        mockMvc.perform(get(url)).andExpect(status().isOk()).andExpect(content().bytes(PNG));

        // El equipo también lo ve y puede añadir más; otro cliente no
        mockMvc.perform(withToken(get("/api/requirements/" + pedido), admin))
                .andExpect(jsonPath("$.data.attachments.length()").value(2));
        attach(admin, pedido, file("otra.png", "image/png", PNG)).andExpect(status().isOk());
        attach(beto, pedido, file("ajena.png", "image/png", PNG)).andExpect(status().isForbidden());

        // Se validan igual que las evidencias, y hace falta al menos un archivo
        attach(ana, pedido, file("nota.txt", "text/plain", new byte[]{1})).andExpect(status().isBadRequest());
        attach(ana, pedido).andExpect(status().isBadRequest());

        // Al borrar el requerimiento se van también sus adjuntos
        mockMvc.perform(withToken(delete("/api/requirements/" + pedido), admin)).andExpect(status().isOk());
        mockMvc.perform(get(url)).andExpect(status().isNotFound());
    }

    @Test
    void elEquipoPoneUnEnlaceComoEvidenciaDeUnAvance() throws Exception {
        String admin = adminToken();
        Integer requirement = createRequirement(admin, "Corrección con evidencia por enlace");

        String body = progressWithLinks(admin, requirement, "https://example.com/capturas/despues.png", " https://example.com/demo.mp4?v=2 ")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.updates[0].evidences.length()").value(3))
                .andExpect(jsonPath("$.data.updates[0].evidences[1].external").value(true))
                .andExpect(jsonPath("$.data.updates[0].evidences[1].url").value("https://example.com/capturas/despues.png"))
                .andExpect(jsonPath("$.data.updates[0].evidences[1].fileName").value("despues.png"))
                .andExpect(jsonPath("$.data.updates[0].evidences[1].video").value(false))
                .andExpect(jsonPath("$.data.updates[0].evidences[2].url").value("https://example.com/demo.mp4?v=2"))
                .andExpect(jsonPath("$.data.updates[0].evidences[2].video").value(true))
                .andReturn().getResponse().getContentAsString();

        // El archivo subido sigue descargándose; el enlace no se guarda aquí, así que no tiene archivo propio
        String uploaded = JsonPath.read(body, "$.data.updates[0].evidences[0].url");
        mockMvc.perform(get(uploaded)).andExpect(status().isOk()).andExpect(content().bytes(PNG));
        String linkId = JsonPath.read(body, "$.data.updates[0].evidences[1].id");
        mockMvc.perform(get("/api/files/" + linkId)).andExpect(status().isNotFound());

        // Solo direcciones http o https
        progressWithLinks(admin, requirement, "javascript:alert(1)").andExpect(status().isBadRequest());
        progressWithLinks(admin, requirement, "ftp://example.com/a.png").andExpect(status().isBadRequest());
        progressWithLinks(admin, requirement, "no es un enlace").andExpect(status().isBadRequest());

        // Borrar un avance con enlaces funciona igual
        Integer updateId = JsonPath.read(body, "$.data.updates[0].id");
        mockMvc.perform(withToken(delete("/api/progress/" + updateId), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.updates.length()").value(0));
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

    private ResultActions attach(String token, Integer requirementId, MockMultipartFile... files) throws Exception {
        MockMultipartHttpServletRequestBuilder request = multipart("/api/requirements/{id}/attachments", requirementId);
        for (MockMultipartFile file : files) {
            request.file(file);
        }
        return mockMvc.perform(request.header("Authorization", "Bearer " + token));
    }

    private ResultActions progressWithLinks(String token, Integer requirementId, String... links) throws Exception {
        MockMultipartHttpServletRequestBuilder request = multipart("/api/requirements/{id}/progress", requirementId);
        request.file(file("captura.png", "image/png", PNG));
        request.param("description", "Quedó corregido").param("percent", "50").param("links", links);
        return mockMvc.perform(request.header("Authorization", "Bearer " + token));
    }
}

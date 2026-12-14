package com.uai.hackaton_base.modules.users;

import com.uai.hackaton_base.support.ApiTestSupport;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Borrar cuentas que ya participan en un proyecto o que ya registraron algo. */
class UserDeleteTest extends ApiTestSupport {

    @Test
    void unaCuentaQueSoloEsMiembroDeUnProyectoSeElimina() throws Exception {
        String admin = adminToken();
        Integer userId = createUser("miembro.sin.historial@example.com", "USER");
        addMember(projectId(), userId);

        mockMvc.perform(withToken(delete("/api/users/" + userId), admin)).andExpect(status().isOk());

        mockMvc.perform(withToken(get("/api/users/" + userId), admin)).andExpect(status().isNotFound());
        mockMvc.perform(withToken(get("/api/projects/" + projectId()), admin))
                .andExpect(jsonPath("$.data.members[?(@.id == " + userId + ")]").isEmpty());
    }

    @Test
    void unaCuentaQueYaRegistroAlgoNoSeEliminaYElMensajeDiceQueHacer() throws Exception {
        String admin = adminToken();
        String client = tokenFor("cliente.con.historial@example.com", "USER");
        mockMvc.perform(json(withToken(post("/api/requirements"), client), """
                        {"projectId": %d, "title": "Pedido de quien luego se intenta borrar", "description": "x", "priority": "LOW"}
                        """.formatted(projectId())))
                .andExpect(status().isCreated());
        String users = mockMvc.perform(withToken(get("/api/users").param("search", "cliente.con.historial"), admin))
                .andReturn().getResponse().getContentAsString();
        Integer userId = com.jayway.jsonpath.JsonPath.read(users, "$.data.content[0].id");

        mockMvc.perform(withToken(delete("/api/users/" + userId), admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("ya registró")));

        // Sigue existiendo y sigue en su proyecto
        mockMvc.perform(withToken(get("/api/users/" + userId), admin)).andExpect(status().isOk());
        mockMvc.perform(withToken(get("/api/projects/" + projectId()), admin))
                .andExpect(jsonPath("$.data.members[?(@.id == " + userId + ")]").isNotEmpty());
    }
}

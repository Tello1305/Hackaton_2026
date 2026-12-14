package com.uai.hackaton_base.modules.projects;

import com.uai.hackaton_base.support.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Con un solo proyecto nadie tiene que pensar en proyectos: BOSS existe desde el arranque
 * y cada cuenta nueva entra sola en él. Es como funciona el sistema por defecto.
 */
@TestPropertySource(properties = "app.projects.auto-join-default=true")
class DefaultProjectTest extends ApiTestSupport {

    @Test
    void elProyectoPorDefectoExisteDesdeElArranque() throws Exception {
        mockMvc.perform(withToken(get("/api/projects"), adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].name").value("BOSS"))
                .andExpect(jsonPath("$.data[0].client").value("IBR"))
                .andExpect(jsonPath("$.data[0].status").value("ACTIVE"));
    }

    @Test
    void unaCuentaCreadaPorLaGerenciaEntraSolaEnElProyecto() throws Exception {
        createUser("tecnico-nuevo@waytech.com", "SUPERVISOR");
        String technician = loginAndGetToken("tecnico-nuevo@waytech.com", "clave123");

        mockMvc.perform(withToken(get("/api/projects"), technician))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].name").value("BOSS"))
                .andExpect(jsonPath("$.data[0].members[*].name", org.hamcrest.Matchers.hasItem("Persona SUPERVISOR")));
    }

    @Test
    void quienSeRegistraPorSuCuentaPuedePedirUnRequerimientoEnseguida() throws Exception {
        mockMvc.perform(json(post("/api/auth/register"), """
                        {"name": "Cliente nuevo", "email": "cliente-nuevo@ibr.com", "password": "clave123"}
                        """))
                .andExpect(status().isCreated());
        String client = loginAndGetToken("cliente-nuevo@ibr.com", "clave123");

        String projects = mockMvc.perform(withToken(get("/api/projects"), client))
                .andExpect(jsonPath("$.data[0].name").value("BOSS"))
                .andReturn().getResponse().getContentAsString();
        Integer boss = com.jayway.jsonpath.JsonPath.read(projects, "$.data[0].id");

        mockMvc.perform(json(withToken(post("/api/requirements"), client), """
                        {"projectId": %d, "title": "Mi primer pedido", "priority": "MEDIUM"}
                        """.formatted(boss)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.project.name").value("BOSS"));
    }

    @Test
    void laGerenciaNoNecesitaSerMiembro() throws Exception {
        createUser("gerente-nuevo@waytech.com", "ADMIN");
        mockMvc.perform(withToken(get("/api/projects"), loginAndGetToken("gerente-nuevo@waytech.com", "clave123")))
                .andExpect(jsonPath("$.data[0].name").value("BOSS"))
                .andExpect(jsonPath("$.data[0].members[*].name", org.hamcrest.Matchers.not(org.hamcrest.Matchers.hasItem("Persona ADMIN"))));
    }
}

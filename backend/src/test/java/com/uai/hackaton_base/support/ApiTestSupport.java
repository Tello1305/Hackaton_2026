package com.uai.hackaton_base.support;

import com.jayway.jsonpath.JsonPath;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base para pruebas de la API completa (con seguridad activada y base H2 en memoria).
 * Cada clase de prueba arranca con la base limpia y el administrador inicial ya creado.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
public abstract class ApiTestSupport {

    protected static final String ADMIN_EMAIL = "admin@hackaton.com";
    protected static final String ADMIN_PASSWORD = "admin123";

    @Autowired
    protected MockMvc mockMvc;

    protected String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = login(email, password).andExpect(status().isOk()).andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.token");
    }

    protected ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "password": "%s"}
                        """.formatted(email, password)));
    }

    protected String adminToken() throws Exception {
        return loginAndGetToken(ADMIN_EMAIL, ADMIN_PASSWORD);
    }

    protected static MockHttpServletRequestBuilder withToken(MockHttpServletRequestBuilder request, String token) {
        return request.header("Authorization", "Bearer " + token);
    }

    protected static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    // ---------------------------------------------------------------- Proyectos y personas

    /** Proyecto compartido por las pruebas de una clase. Se crea la primera vez que se pide. */
    protected Integer projectId() throws Exception {
        return projectNamed("Proyecto de pruebas");
    }

    /** Devuelve el id del proyecto con ese nombre; si no existe, lo crea (sin miembros). */
    protected Integer projectNamed(String name) throws Exception {
        String admin = adminToken();
        String list = mockMvc.perform(withToken(get("/api/projects"), admin)).andReturn().getResponse().getContentAsString();
        java.util.List<Integer> ids = JsonPath.read(list, "$.data[?(@.name=='" + name + "')].id");
        if (!ids.isEmpty()) {
            return ids.get(0);
        }
        String created = mockMvc.perform(json(withToken(post("/api/projects"), admin), """
                        {"name": "%s", "client": "Cliente de pruebas"}
                        """.formatted(name)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(created, "$.data.id");
    }

    /** Crea una persona con ese rol (USER = cliente, SUPERVISOR = equipo técnico) y devuelve su id. */
    protected Integer createUser(String email, String role) throws Exception {
        String created = mockMvc.perform(json(withToken(post("/api/users"), adminToken()), """
                        {"name": "Persona %s", "email": "%s", "password": "clave123", "role": "%s"}
                        """.formatted(role, email, role)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(created, "$.data.id");
    }

    /** Añade a una persona como miembro de un proyecto, conservando a los que ya estaban. */
    protected void addMember(Integer projectId, Integer userId) throws Exception {
        String admin = adminToken();
        String project = mockMvc.perform(withToken(get("/api/projects/" + projectId), admin)).andReturn().getResponse().getContentAsString();
        java.util.List<Integer> members = new java.util.ArrayList<>(JsonPath.<java.util.List<Integer>>read(project, "$.data.members[*].id"));
        members.add(userId);
        mockMvc.perform(json(withToken(put("/api/projects/" + projectId), admin), """
                        {"name": "%s", "memberIds": %s}
                        """.formatted(JsonPath.<String>read(project, "$.data.name"), members)))
                .andExpect(status().isOk());
    }

    /** Crea una persona, la hace miembro del proyecto de pruebas y devuelve su token de sesión. */
    protected String tokenFor(String email, String role) throws Exception {
        addMember(projectId(), createUser(email, role));
        return loginAndGetToken(email, "clave123");
    }
}

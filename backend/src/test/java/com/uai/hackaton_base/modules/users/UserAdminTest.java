package com.uai.hackaton_base.modules.users;

import com.jayway.jsonpath.JsonPath;
import com.uai.hackaton_base.support.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Administración de usuarios y permisos por rol. */
class UserAdminTest extends ApiTestSupport {

    private Integer createUser(String adminToken, String name, String email, String role) throws Exception {
        MvcResult result = mockMvc.perform(json(withToken(post("/api/users"), adminToken), """
                        {"name": "%s", "email": "%s", "password": "clave123", "role": "%s"}
                        """.formatted(name, email, role)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.role").value(role))
                .andExpect(jsonPath("$.data.active").value(true))
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.id");
    }

    @Test
    void soloElAdministradorGestionaUsuarios() throws Exception {
        String admin = adminToken();
        createUser(admin, "Sara Supervisor", "sara@correo.com", "SUPERVISOR");
        createUser(admin, "Uriel Usuario", "uriel@correo.com", "USER");

        for (String email : new String[]{"sara@correo.com", "uriel@correo.com"}) {
            String token = loginAndGetToken(email, "clave123");
            mockMvc.perform(withToken(get("/api/users"), token))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.message").value("Acceso denegado: no tienes permisos para este recurso"));
            mockMvc.perform(json(withToken(post("/api/users"), token), """
                            {"name": "X", "email": "x@correo.com", "password": "clave123", "role": "ADMIN"}
                            """))
                    .andExpect(status().isForbidden());
            // pero sí usan el resto del sistema
            mockMvc.perform(withToken(get("/api/items"), token)).andExpect(status().isOk());
        }
    }

    @Test
    void elAdministradorBuscaYFiltraUsuarios() throws Exception {
        String admin = adminToken();
        createUser(admin, "Bruno Buscado", "bruno@correo.com", "SUPERVISOR");

        mockMvc.perform(withToken(get("/api/users").param("search", "buscado"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].email").value("bruno@correo.com"))
                .andExpect(jsonPath("$.data.page.totalElements").value(1));

        mockMvc.perform(withToken(get("/api/users").param("role", "ADMIN"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].email").value(ADMIN_EMAIL));

        // Sin ningún filtro devuelve a todos.
        mockMvc.perform(withToken(get("/api/users"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page.totalElements").value(greaterThanOrEqualTo(2)));

        mockMvc.perform(withToken(get("/api/users").param("search", "BUSCADO").param("role", "SUPERVISOR"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1));
    }

    @Test
    void unaCuentaDesactivadaNoPuedeEntrarNiUsarSuToken() throws Exception {
        String admin = adminToken();
        Integer id = createUser(admin, "Dana Desactivada", "dana@correo.com", "USER");
        String danaToken = loginAndGetToken("dana@correo.com", "clave123");

        mockMvc.perform(json(withToken(put("/api/users/" + id), admin), """
                        {"name": "Dana Desactivada", "email": "dana@correo.com", "role": "USER", "active": false}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));

        login("dana@correo.com", "clave123")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Tu cuenta está desactivada. Pide a un administrador que la reactive"));
        mockMvc.perform(withToken(get("/api/auth/me"), danaToken)).andExpect(status().isUnauthorized());
    }

    @Test
    void elAdministradorCambiaElRolYRestableceLaContrasena() throws Exception {
        String admin = adminToken();
        Integer id = createUser(admin, "Pablo Promovido", "pablo@correo.com", "USER");

        mockMvc.perform(json(withToken(put("/api/users/" + id), admin), """
                        {"name": "Pablo Promovido", "email": "pablo@correo.com", "role": "ADMIN", "active": true}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("ADMIN"));

        mockMvc.perform(json(withToken(put("/api/users/" + id + "/password"), admin), """
                        {"password": "restablecida1"}
                        """))
                .andExpect(status().isOk());

        String pablo = loginAndGetToken("pablo@correo.com", "restablecida1");
        mockMvc.perform(withToken(get("/api/users"), pablo)).andExpect(status().isOk());
    }

    @Test
    void elAdministradorNoPuedeBloquearseASiMismo() throws Exception {
        String admin = adminToken();
        MvcResult me = mockMvc.perform(withToken(get("/api/auth/me"), admin)).andReturn();
        Integer myId = JsonPath.read(me.getResponse().getContentAsString(), "$.data.id");

        mockMvc.perform(withToken(delete("/api/users/" + myId), admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("No puedes eliminar tu propia cuenta"));

        mockMvc.perform(json(withToken(put("/api/users/" + myId), admin), """
                        {"name": "Administrador", "email": "admin@hackaton.com", "role": "USER", "active": true}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("No puedes quitarte a ti mismo el acceso de administrador"));
    }

    @Test
    void emailDuplicadoYUsuarioInexistente() throws Exception {
        String admin = adminToken();
        createUser(admin, "Eva", "eva@correo.com", "USER");

        mockMvc.perform(json(withToken(post("/api/users"), admin), """
                        {"name": "Eva 2", "email": "EVA@correo.com", "password": "clave123", "role": "USER"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Ya existe una cuenta registrada con ese email"));

        mockMvc.perform(withToken(get("/api/users/99999"), admin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Usuario con id 99999 no encontrado"));
    }

    @Test
    void elAdministradorEliminaUnUsuario() throws Exception {
        String admin = adminToken();
        Integer id = createUser(admin, "Bea Borrada", "bea@correo.com", "USER");

        mockMvc.perform(withToken(delete("/api/users/" + id), admin)).andExpect(status().isOk());
        mockMvc.perform(withToken(get("/api/users/" + id), admin)).andExpect(status().isNotFound());
        login("bea@correo.com", "clave123").andExpect(status().isUnauthorized());
    }
}

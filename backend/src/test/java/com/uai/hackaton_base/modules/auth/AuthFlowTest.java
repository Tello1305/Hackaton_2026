package com.uai.hackaton_base.modules.auth;

import com.jayway.jsonpath.JsonPath;
import com.uai.hackaton_base.support.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Registro, inicio de sesión y gestión de la cuenta propia. */
class AuthFlowTest extends ApiTestSupport {

    @Test
    void elAdministradorInicialPuedeEntrar() throws Exception {
        login(ADMIN_EMAIL, ADMIN_PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.user.role").value("ADMIN"));
    }

    @Test
    void contrasenaIncorrectaDevuelve401() throws Exception {
        login(ADMIN_EMAIL, "clave-mala")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Credenciales inválidas"));
    }

    @Test
    void sinTokenLasRutasProtegidasDevuelven401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
        mockMvc.perform(get("/api/items")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/items").header("Authorization", "Bearer token-falso"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void laRutaDeSaludEsPublica() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.securityEnabled").value(true));
    }

    @Test
    void registrarseCreaUnUsuarioConRolUserYPermiteEntrar() throws Exception {
        MvcResult result = mockMvc.perform(json(post("/api/auth/register"), """
                        {"name": "Ana Pérez", "email": "Ana@Correo.com", "password": "secreto1"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.user.email").value("ana@correo.com"))
                .andExpect(jsonPath("$.data.user.role").value("USER"))
                .andReturn();
        String token = JsonPath.read(result.getResponse().getContentAsString(), "$.data.token");

        mockMvc.perform(withToken(get("/api/auth/me"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Ana Pérez"));

        mockMvc.perform(json(post("/api/auth/register"), """
                        {"name": "Otra Ana", "email": "ana@correo.com", "password": "secreto1"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Ya existe una cuenta registrada con ese email"));
    }

    @Test
    void registroInvalidoDevuelveLosErroresPorCampo() throws Exception {
        mockMvc.perform(json(post("/api/auth/register"), """
                        {"name": "", "email": "no-es-email", "password": "123"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.name").isNotEmpty())
                .andExpect(jsonPath("$.data.email").value("Formato de email inválido"))
                .andExpect(jsonPath("$.data.password").isNotEmpty());
    }

    @Test
    void elUsuarioEditaSuPerfilYCambiaSuContrasena() throws Exception {
        mockMvc.perform(json(post("/api/auth/register"), """
                {"name": "Luis", "email": "luis@correo.com", "password": "inicial1"}
                """)).andExpect(status().isCreated());
        String token = loginAndGetToken("luis@correo.com", "inicial1");

        mockMvc.perform(json(withToken(put("/api/auth/me"), token), """
                        {"name": "Luis Gómez"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Luis Gómez"));

        mockMvc.perform(json(withToken(put("/api/auth/me/password"), token), """
                        {"currentPassword": "equivocada", "newPassword": "nueva123"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La contraseña actual no es correcta"));

        mockMvc.perform(json(withToken(put("/api/auth/me/password"), token), """
                        {"currentPassword": "inicial1", "newPassword": "nueva123"}
                        """))
                .andExpect(status().isOk());

        login("luis@correo.com", "inicial1").andExpect(status().isUnauthorized());
        login("luis@correo.com", "nueva123").andExpect(status().isOk());
    }
}

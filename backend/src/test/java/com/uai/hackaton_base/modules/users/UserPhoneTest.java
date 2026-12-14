package com.uai.hackaton_base.modules.users;

import com.jayway.jsonpath.JsonPath;
import com.uai.hackaton_base.modules.users.application.UserService;
import com.uai.hackaton_base.modules.users.domain.Role;
import com.uai.hackaton_base.support.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Número de WhatsApp de cada usuario: es el dato con el que el bot reconoce quién le escribe. */
class UserPhoneTest extends ApiTestSupport {

    @Autowired
    private UserService userService;

    private Integer createUser(String adminToken, String email, String role, String phone) throws Exception {
        MvcResult result = mockMvc.perform(json(withToken(post("/api/users"), adminToken), """
                        {"name": "Persona", "email": "%s", "password": "clave123", "role": "%s", "phone": "%s"}
                        """.formatted(email, role, phone)))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.id");
    }

    @Test
    void elNumeroSeGuardaLimpioYApareceEnLaLista() throws Exception {
        String admin = adminToken();
        Integer id = createUser(admin, "nora@correo.com", "ADMIN", "+51 987 654 321");

        mockMvc.perform(withToken(get("/api/users/" + id), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.phone").value("+51987654321"));

        // También se puede buscar a la persona por su número.
        mockMvc.perform(withToken(get("/api/users").param("search", "987654"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].email").value("nora@correo.com"));
    }

    @Test
    void elNumeroEsOpcional() throws Exception {
        String admin = adminToken();
        mockMvc.perform(json(withToken(post("/api/users"), admin), """
                        {"name": "Sin Número", "email": "sin-numero@correo.com", "password": "clave123", "role": "USER"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.phone").doesNotExist());
        mockMvc.perform(json(withToken(post("/api/users"), admin), """
                        {"name": "Vacío", "email": "vacio@correo.com", "password": "clave123", "role": "USER", "phone": "  "}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.phone").doesNotExist());
    }

    @Test
    void rechazaUnNumeroSinCodigoDePais() throws Exception {
        mockMvc.perform(json(withToken(post("/api/users"), adminToken()), """
                        {"name": "Mal Número", "email": "mal@correo.com", "password": "clave123", "role": "USER", "phone": "987654321"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.phone").value("Escribe el número con el código de país, por ejemplo +51 987 654 321"));
    }

    @Test
    void dosCuentasNoCompartenNumero() throws Exception {
        String admin = adminToken();
        createUser(admin, "primera@correo.com", "USER", "+51 911 111 111");
        Integer otra = createUser(admin, "segunda@correo.com", "USER", "+51 922 222 222");

        mockMvc.perform(json(withToken(post("/api/users"), admin), """
                        {"name": "Repetida", "email": "repetida@correo.com", "password": "clave123", "role": "USER", "phone": "+51911111111"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Ya existe una cuenta con ese número de WhatsApp"));

        mockMvc.perform(json(withToken(put("/api/users/" + otra), admin), """
                        {"name": "Persona", "email": "segunda@correo.com", "role": "USER", "active": true, "phone": "+51 911 111 111"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Ya existe una cuenta con ese número de WhatsApp"));

        // Guardar la misma cuenta con su propio número no es un duplicado; y se puede quitar.
        mockMvc.perform(json(withToken(put("/api/users/" + otra), admin), """
                        {"name": "Persona", "email": "segunda@correo.com", "role": "USER", "active": true, "phone": "+51 922 222 222"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.phone").value("+51922222222"));
        mockMvc.perform(json(withToken(put("/api/users/" + otra), admin), """
                        {"name": "Persona", "email": "segunda@correo.com", "role": "USER", "active": true, "phone": null}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.phone").doesNotExist());
    }

    @Test
    void cadaPersonaPoneSuNumeroDesdeSuPerfil() throws Exception {
        String admin = adminToken();
        mockMvc.perform(json(withToken(put("/api/auth/me"), admin), """
                        {"name": "Administrador", "phone": "+51 933 333 333"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.phone").value("+51933333333"));
        mockMvc.perform(withToken(get("/api/auth/me"), admin))
                .andExpect(jsonPath("$.data.phone").value("+51933333333"));

        createUser(admin, "ocupado@correo.com", "USER", "+51 944 444 444");
        mockMvc.perform(json(withToken(put("/api/auth/me"), admin), """
                        {"name": "Administrador", "phone": "+51 944 444 444"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Ya existe una cuenta con ese número de WhatsApp"));
    }

    @Test
    void elBotEncuentraALaPersonaPorElNumeroQueLeEscribe() throws Exception {
        String admin = adminToken();
        Integer id = createUser(admin, "wanda@correo.com", "SUPERVISOR", "+51 955 555 555");

        assertThat(userService.findByPhone("51955555555")).hasValueSatisfying(user -> {
            assertThat(user.getEmail()).isEqualTo("wanda@correo.com");
            assertThat(user.getRole()).isEqualTo(Role.SUPERVISOR);
        });
        assertThat(userService.findByPhone("whatsapp:+51955555555")).isPresent();
        assertThat(userService.findByPhone("51955555555@c.us")).isPresent();
        assertThat(userService.findByPhone("51900000000")).isEmpty();
        assertThat(userService.findByPhone("hola")).isEmpty();

        // Una cuenta desactivada tampoco pasa por el bot.
        mockMvc.perform(json(withToken(put("/api/users/" + id), admin), """
                        {"name": "Persona", "email": "wanda@correo.com", "role": "SUPERVISOR", "active": false, "phone": "+51 955 555 555"}
                        """))
                .andExpect(status().isOk());
        assertThat(userService.findByPhone("51955555555")).isEmpty();
    }
}

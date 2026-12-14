package com.uai.hackaton_base.modules.requirements;

import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Conformidad del cliente: aprueba o devuelve un requerimiento que el equipo dio por terminado. */
class ConformityTest extends RequirementTestSupport {

    @Test
    void alCerrarQuedaEsperandoLaConformidadYElClienteLaDa() throws Exception {
        String admin = adminToken();
        String client = tokenFor("cliente.conforme@example.com", "USER");
        Integer id = closedRequirement(client, admin, "Reporte que el cliente aprueba");

        mockMvc.perform(withToken(get("/api/requirements/" + id), client))
                .andExpect(jsonPath("$.data.status").value("CLOSED"))
                .andExpect(jsonPath("$.data.awaitingApproval").value(true))
                .andExpect(jsonPath("$.data.approvedAt").doesNotExist())
                .andExpect(jsonPath("$.data.reviews.length()").value(0));
        mockMvc.perform(withToken(get("/api/requirements").param("search", "Reporte que el cliente aprueba"), client))
                .andExpect(jsonPath("$.data.content[0].awaitingApproval").value(true));

        mockMvc.perform(json(withToken(post("/api/requirements/" + id + "/approve"), client), """
                        {"comment": "Probado en tienda, todo correcto"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLOSED"))
                .andExpect(jsonPath("$.data.awaitingApproval").value(false))
                .andExpect(jsonPath("$.data.approvedAt").exists())
                .andExpect(jsonPath("$.data.approvedBy.name").value("Persona USER"))
                .andExpect(jsonPath("$.data.reviews.length()").value(1))
                .andExpect(jsonPath("$.data.reviews[0].decision").value("APPROVED"))
                .andExpect(jsonPath("$.data.reviews[0].comment").value("Probado en tienda, todo correcto"))
                .andExpect(jsonPath("$.data.reviews[0].author.name").value("Persona USER"));

        // La conformidad se da una sola vez y ya no se puede devolver
        mockMvc.perform(withToken(post("/api/requirements/" + id + "/approve"), client)).andExpect(status().isBadRequest());
        mockMvc.perform(json(withToken(post("/api/requirements/" + id + "/return"), client), """
                {"reason": "Me arrepentí"}
                """)).andExpect(status().isBadRequest());
        mockMvc.perform(withToken(get("/api/requirements").param("search", "Reporte que el cliente aprueba"), client))
                .andExpect(jsonPath("$.data.content[0].awaitingApproval").value(false))
                .andExpect(jsonPath("$.data.content[0].approvedAt").exists());
    }

    @Test
    void siElClienteLoDevuelveVuelveAEstarEnProgresoConSuMotivo() throws Exception {
        String admin = adminToken();
        String client = tokenFor("cliente.devuelve@example.com", "USER");
        Integer id = closedRequirement(client, admin, "Cierre de caja que se devuelve");

        // Devolver exige decir por qué
        mockMvc.perform(withToken(post("/api/requirements/" + id + "/return"), client)).andExpect(status().isBadRequest());
        mockMvc.perform(json(withToken(post("/api/requirements/" + id + "/return"), client), """
                {"reason": "   "}
                """)).andExpect(status().isBadRequest());

        mockMvc.perform(json(withToken(post("/api/requirements/" + id + "/return"), client), """
                        {"reason": "El total no cuadra con los vales de descuento"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.data.awaitingApproval").value(false))
                .andExpect(jsonPath("$.data.closedAt").doesNotExist())
                .andExpect(jsonPath("$.data.closedBy").doesNotExist())
                .andExpect(jsonPath("$.data.reviews.length()").value(1))
                .andExpect(jsonPath("$.data.reviews[0].decision").value("RETURNED"))
                .andExpect(jsonPath("$.data.reviews[0].comment").value("El total no cuadra con los vales de descuento"));

        // El equipo sigue trabajando, lo vuelve a cerrar y ahora sí hay conformidad. La devolución sigue en el historial.
        addProgress(admin, id, "Corregido el cálculo de vales", "100").andExpect(status().isOk());
        mockMvc.perform(withToken(post("/api/requirements/" + id + "/close"), admin))
                .andExpect(jsonPath("$.data.awaitingApproval").value(true));
        mockMvc.perform(withToken(post("/api/requirements/" + id + "/approve"), client))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.awaitingApproval").value(false))
                .andExpect(jsonPath("$.data.reviews.length()").value(2))
                .andExpect(jsonPath("$.data.reviews[0].decision").value("APPROVED"))
                .andExpect(jsonPath("$.data.reviews[1].decision").value("RETURNED"));
    }

    @Test
    void soloSeApruebaODevuelveUnRequerimientoCerrado() throws Exception {
        String admin = adminToken();
        Integer id = createRequirement(admin, "Todavía en trabajo");
        addProgress(admin, id, "A medias", "50").andExpect(status().isOk());

        mockMvc.perform(withToken(get("/api/requirements/" + id), admin))
                .andExpect(jsonPath("$.data.awaitingApproval").value(false));
        mockMvc.perform(withToken(post("/api/requirements/" + id + "/approve"), admin)).andExpect(status().isBadRequest());
        mockMvc.perform(json(withToken(post("/api/requirements/" + id + "/return"), admin), """
                {"reason": "No está terminado"}
                """)).andExpect(status().isBadRequest());
    }

    @Test
    void laConformidadEsDelClienteODeLaGerenciaNuncaDelEquipoTecnico() throws Exception {
        String admin = adminToken();
        String technician = tokenFor("tecnico.conformidad@example.com", "SUPERVISOR");
        Integer id = closedRequirement(admin, admin, "Quien lo hizo no lo aprueba");

        mockMvc.perform(withToken(post("/api/requirements/" + id + "/approve"), technician)).andExpect(status().isForbidden());
        mockMvc.perform(json(withToken(post("/api/requirements/" + id + "/return"), technician), """
                {"reason": "No me toca"}
                """)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/requirements/" + id + "/approve")).andExpect(status().isUnauthorized());

        // Un cliente de otro proyecto tampoco
        Integer otherProject = projectNamed("Otro sistema");
        Integer outsiderId = createUser("cliente.ajeno.conformidad@example.com", "USER");
        addMember(otherProject, outsiderId);
        String outsider = loginAndGetToken("cliente.ajeno.conformidad@example.com", "clave123");
        mockMvc.perform(withToken(post("/api/requirements/" + id + "/approve"), outsider)).andExpect(status().isForbidden());

        // La gerencia puede registrar una conformidad que el cliente dio por otro medio
        mockMvc.perform(json(withToken(post("/api/requirements/" + id + "/approve"), admin), """
                        {"comment": "Conformidad recibida por correo"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.approvedBy.name").value("Administrador"));
    }

    @Test
    void elResumenCuentaLosQueEsperanConformidadYAlBorrarSeVaSuHistorial() throws Exception {
        String admin = adminToken();
        Integer project = projectNamed("Proyecto de conformidades");
        Integer waiting = closedRequirementIn(admin, admin, project, "Espera conformidad");
        Integer approved = closedRequirementIn(admin, admin, project, "Ya tiene conformidad");
        mockMvc.perform(withToken(post("/api/requirements/" + approved + "/approve"), admin)).andExpect(status().isOk());

        mockMvc.perform(withToken(get("/api/requirements/overview").param("projectId", project.toString()), admin))
                .andExpect(jsonPath("$.data.closed").value(2))
                .andExpect(jsonPath("$.data.awaitingApproval").value(1));
        mockMvc.perform(withToken(get("/api/requirements").param("projectId", project.toString())
                        .param("awaitingApproval", "true"), admin))
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(waiting));

        // Un requerimiento con conformidades se puede eliminar entero
        mockMvc.perform(withToken(delete("/api/requirements/" + approved), admin)).andExpect(status().isOk());
        mockMvc.perform(withToken(get("/api/requirements/" + approved), admin)).andExpect(status().isNotFound());
    }

    private Integer closedRequirement(String requester, String team, String title) throws Exception {
        return closedRequirementIn(requester, team, projectId(), title);
    }

    /** Un requerimiento que pidió "requester" y que "team" llevó al 100 % y cerró. */
    private Integer closedRequirementIn(String requester, String team, Integer projectId, String title) throws Exception {
        String created = mockMvc.perform(json(withToken(post("/api/requirements"), requester), """
                        {"projectId": %d, "title": "%s", "description": "Detalle", "priority": "MEDIUM"}
                        """.formatted(projectId, title)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Integer id = com.jayway.jsonpath.JsonPath.read(created, "$.data.id");
        addProgress(team, id, "Terminado", "100").andExpect(status().isOk());
        mockMvc.perform(json(withToken(post("/api/requirements/" + id + "/close"), team), """
                {"note": "Listo para revisión del cliente"}
                """)).andExpect(status().isOk());
        return id;
    }
}

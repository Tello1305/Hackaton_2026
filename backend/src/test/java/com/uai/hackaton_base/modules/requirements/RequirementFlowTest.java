package com.uai.hackaton_base.modules.requirements;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Recorrido principal del reto: requerimiento, avances con evidencias, riesgos y cierre. */
class RequirementFlowTest extends RequirementTestSupport {

    private static final byte[] PNG = "contenido-de-una-imagen".getBytes(StandardCharsets.UTF_8);
    private static final byte[] MP4 = "0123456789-contenido-de-un-video".getBytes(StandardCharsets.UTF_8);

    @Test
    void elClienteRegistraUnRequerimientoYApareceEnLaLista() throws Exception {
        String client = tokenFor("cliente-lista@ibr.com", "USER");
        Integer id = createRequirement(client, "Reporte de ventas por tienda");
        String code = "REQ-%03d".formatted(id);

        mockMvc.perform(withToken(get("/api/requirements/" + id), client))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value(code))
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.priority").value("HIGH"))
                .andExpect(jsonPath("$.data.progress").value(0))
                .andExpect(jsonPath("$.data.createdBy.name").value("Persona USER"))
                .andExpect(jsonPath("$.data.updates.length()").value(0))
                .andExpect(jsonPath("$.data.risks.length()").value(0));

        // Se encuentra por su título y también por su código
        mockMvc.perform(withToken(get("/api/requirements").param("search", "ventas por tienda"), client))
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].code").value(code));
        mockMvc.perform(withToken(get("/api/requirements").param("search", code.toLowerCase()), client))
                .andExpect(jsonPath("$.data.content[0].id").value(id));
    }

    @Test
    void unRequerimientoNecesitaTituloYPrioridad() throws Exception {
        mockMvc.perform(json(withToken(post("/api/requirements"), adminToken()), """
                        {"title": "  ", "description": "Sin título"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.title").value("Escribe un título"))
                .andExpect(jsonPath("$.data.priority").value("Elige una prioridad"));
    }

    @Test
    void sinSesionNoSeVenLosRequerimientos() throws Exception {
        mockMvc.perform(get("/api/requirements")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/requirements/export")).andExpect(status().isUnauthorized());
    }

    @Test
    void unAvanceConImagenYVideoQuedaLigadoAlRequerimientoYSeConsulta() throws Exception {
        String admin = adminToken();
        Integer id = createRequirement(admin, "Módulo de inventario");

        MvcResult result = addProgress(admin, id, "Pantalla de stock lista", "40",
                file("captura.png", "image/png", PNG), file("demo.mp4", "video/mp4", MP4))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.progress").value(40))
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.data.updates.length()").value(1))
                .andExpect(jsonPath("$.data.updates[0].requirementId").value(id))
                .andExpect(jsonPath("$.data.updates[0].percent").value(40))
                .andExpect(jsonPath("$.data.updates[0].author.name").value("Administrador"))
                .andExpect(jsonPath("$.data.updates[0].evidences.length()").value(2))
                .andExpect(jsonPath("$.data.updates[0].evidences[?(@.fileName=='demo.mp4')].video").value(true))
                .andReturn();

        // El avance registrado se consulta después desde la misma solución, con sus evidencias
        String body = mockMvc.perform(withToken(get("/api/requirements/" + id), admin))
                .andExpect(jsonPath("$.data.updates[0].description").value("Pantalla de stock lista"))
                .andExpect(jsonPath("$.data.updates[0].evidences.length()").value(2))
                .andReturn().getResponse().getContentAsString();
        // ...y es exactamente lo mismo que se devolvió al registrarlo
        assertThat(JsonPath.<Object>read(body, "$.data"))
                .isEqualTo(JsonPath.<Object>read(result.getResponse().getContentAsString(), "$.data"));

        // Cada evidencia se abre con su enlace, sin token (así la carga una etiqueta <img> o <video>)
        String imageUrl = first(body, "$.data.updates[0].evidences[?(@.fileName=='captura.png')].url");
        String videoUrl = first(body, "$.data.updates[0].evidences[?(@.fileName=='demo.mp4')].url");
        mockMvc.perform(get(imageUrl))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(result1 -> assertThat(result1.getResponse().getContentAsByteArray()).isEqualTo(PNG));

        // El reproductor de video pide el archivo por partes
        mockMvc.perform(get(videoUrl).header("Range", "bytes=0-9"))
                .andExpect(status().isPartialContent())
                .andExpect(header().string("Content-Range", "bytes 0-9/" + MP4.length))
                .andExpect(result1 -> assertThat(result1.getResponse().getContentAsString()).isEqualTo("0123456789"));
    }

    @Test
    void elPorcentajeSiempreEsElDelUltimoAvance() throws Exception {
        String admin = adminToken();
        Integer id = createRequirement(admin, "Integración con caja");

        addProgress(admin, id, "Primera parte", "30").andExpect(status().isOk());
        addProgress(admin, id, "Segunda parte", "75").andExpect(status().isOk());

        mockMvc.perform(withToken(get("/api/requirements/" + id), admin))
                .andExpect(jsonPath("$.data.progress").value(75))
                .andExpect(jsonPath("$.data.updates.length()").value(2))
                // El más reciente va primero
                .andExpect(jsonPath("$.data.updates[0].description").value("Segunda parte"))
                .andExpect(jsonPath("$.data.updates[1].percent").value(30));

        mockMvc.perform(withToken(get("/api/requirements").param("search", "Integración con caja"), admin))
                .andExpect(jsonPath("$.data.content[0].progress").value(75));
    }

    @Test
    void rechazaAvancesIncompletosOConPorcentajeFueraDeRango() throws Exception {
        String admin = adminToken();
        Integer id = createRequirement(admin, "Validaciones de avance");

        addProgress(admin, id, "Demasiado", "101").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El porcentaje de avance debe estar entre 0 y 100"));
        addProgress(admin, id, "Negativo", "-1").andExpect(status().isBadRequest());
        addProgress(admin, id, "Sin porcentaje", null).andExpect(status().isBadRequest());
        addProgress(admin, id, "   ", "50").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Describe el avance"));
        mockMvc.perform(withToken(get("/api/requirements/" + id), admin))
                .andExpect(jsonPath("$.data.progress").value(0))
                .andExpect(jsonPath("$.data.updates.length()").value(0));

        // Los extremos sí valen
        addProgress(admin, id, "Arranque", "0").andExpect(status().isOk());
        addProgress(admin, id, "Terminado", "100").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.progress").value(100));
    }

    @Test
    void rechazaEvidenciasQueNoSonImagenNiVideoOQueSonDemasiadoGrandes() throws Exception {
        String admin = adminToken();
        Integer id = createRequirement(admin, "Validaciones de evidencia");

        addProgress(admin, id, "Con PDF", "10", file("informe.pdf", "application/pdf", PNG))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("\"informe.pdf\" no es una evidencia válida. "
                        + "Usa imágenes (PNG, JPG, WEBP, GIF) o videos (MP4, WEBM, MOV)"));
        addProgress(admin, id, "Con página web", "10", file("pagina.html", "text/html", PNG))
                .andExpect(status().isBadRequest());
        // En las pruebas el límite es de 1 MB por archivo
        addProgress(admin, id, "Video enorme", "10", file("largo.mp4", "video/mp4", new byte[1024 * 1024 + 1]))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("\"largo.mp4\" supera el máximo de 1 MB por archivo"));

        // Ningún intento fallido dejó un avance a medias
        mockMvc.perform(withToken(get("/api/requirements/" + id), admin))
                .andExpect(jsonPath("$.data.updates.length()").value(0));
    }

    @Test
    void soloElEquipoRegistraAvancesRiesgosYCierres() throws Exception {
        String client = tokenFor("cliente-permisos@ibr.com", "USER");
        String technician = tokenFor("tecnico-permisos@waytech.com", "SUPERVISOR");
        Integer id = createRequirement(client, "Permisos por rol");

        addProgress(client, id, "El cliente no registra avances", "50").andExpect(status().isForbidden());
        addRisk(client, id, "El cliente no registra riesgos").andExpect(status().isForbidden());
        mockMvc.perform(withToken(post("/api/requirements/" + id + "/close"), client)).andExpect(status().isForbidden());

        addProgress(technician, id, "El equipo técnico sí", "50").andExpect(status().isOk());
        addRisk(technician, id, "Riesgo del equipo").andExpect(status().isOk());

        // El cliente sí consulta el avance y los riesgos
        mockMvc.perform(withToken(get("/api/requirements/" + id), client))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.progress").value(50))
                .andExpect(jsonPath("$.data.risks.length()").value(1));
    }

    @Test
    void unClienteSoloEditaSusPropiosRequerimientos() throws Exception {
        String owner = tokenFor("cliente-dueno@ibr.com", "USER");
        String other = tokenFor("cliente-otro@ibr.com", "USER");
        Integer id = createRequirement(owner, "Editable por su dueño");
        String changes = """
                {"title": "Título corregido", "description": "Nuevo detalle", "priority": "LOW"}
                """;

        mockMvc.perform(json(withToken(put("/api/requirements/" + id), other), changes))
                .andExpect(status().isForbidden());
        mockMvc.perform(json(withToken(put("/api/requirements/" + id), owner), changes))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Título corregido"))
                .andExpect(jsonPath("$.data.priority").value("LOW"));
    }

    @Test
    void losRiesgosSeRegistranSeMitiganYSiguenEnElHistorial() throws Exception {
        String admin = adminToken();
        Integer id = createRequirement(admin, "Riesgos de la migración");

        String body = addRisk(admin, id, "El proveedor puede retrasar el acceso")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.risks.length()").value(1))
                .andExpect(jsonPath("$.data.risks[0].status").value("OPEN"))
                .andExpect(jsonPath("$.data.risks[0].level").value("HIGH"))
                .andReturn().getResponse().getContentAsString();
        Integer riskId = JsonPath.read(body, "$.data.risks[0].id");

        mockMvc.perform(withToken(get("/api/requirements").param("search", "Riesgos de la migración"), admin))
                .andExpect(jsonPath("$.data.content[0].openRisks").value(1));

        mockMvc.perform(json(withToken(put("/api/risks/" + riskId + "/mitigate"), admin), """
                        {"mitigation": "Se consiguió un acceso temporal"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("MITIGATED"))
                .andExpect(jsonPath("$.data.mitigation").value("Se consiguió un acceso temporal"))
                .andExpect(jsonPath("$.data.mitigatedAt").exists());
        mockMvc.perform(withToken(put("/api/risks/" + riskId + "/mitigate"), admin))
                .andExpect(status().isBadRequest());

        // Sigue en el historial, ya sin contar como abierto
        mockMvc.perform(withToken(get("/api/requirements/" + id), admin))
                .andExpect(jsonPath("$.data.risks.length()").value(1))
                .andExpect(jsonPath("$.data.risks[0].status").value("MITIGATED"));
        mockMvc.perform(withToken(get("/api/requirements").param("search", "Riesgos de la migración"), admin))
                .andExpect(jsonPath("$.data.content[0].openRisks").value(0));
    }

    @Test
    void unRequerimientoCerradoConservaSuCierreYSusRiesgosYNoAdmiteCambios() throws Exception {
        String admin = adminToken();
        Integer id = createRequirement(admin, "Cierre de requerimiento");
        addProgress(admin, id, "Entregado", "100").andExpect(status().isOk());
        String body = addRisk(admin, id, "Riesgo que queda abierto").andReturn().getResponse().getContentAsString();
        Integer riskId = JsonPath.read(body, "$.data.risks[0].id");

        mockMvc.perform(json(withToken(post("/api/requirements/" + id + "/close"), admin), """
                        {"note": "Validado por IBR en producción"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLOSED"))
                .andExpect(jsonPath("$.data.closedAt").exists())
                .andExpect(jsonPath("$.data.closedBy.name").value("Administrador"))
                .andExpect(jsonPath("$.data.closureNote").value("Validado por IBR en producción"));

        String closed = "Este requerimiento ya está cerrado y no admite cambios";
        addProgress(admin, id, "Fuera de plazo", "50").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(closed));
        addRisk(admin, id, "Riesgo tardío").andExpect(status().isBadRequest());
        mockMvc.perform(withToken(put("/api/risks/" + riskId + "/mitigate"), admin)).andExpect(status().isBadRequest());
        mockMvc.perform(withToken(post("/api/requirements/" + id + "/close"), admin)).andExpect(status().isBadRequest());
        mockMvc.perform(json(withToken(put("/api/requirements/" + id), admin), """
                        {"title": "Otro título", "priority": "LOW"}
                        """))
                .andExpect(status().isBadRequest());

        // Todo sigue tal como quedó al cerrar
        mockMvc.perform(withToken(get("/api/requirements/" + id), admin))
                .andExpect(jsonPath("$.data.status").value("CLOSED"))
                .andExpect(jsonPath("$.data.title").value("Cierre de requerimiento"))
                .andExpect(jsonPath("$.data.progress").value(100))
                .andExpect(jsonPath("$.data.closureNote").value("Validado por IBR en producción"))
                .andExpect(jsonPath("$.data.updates.length()").value(1))
                .andExpect(jsonPath("$.data.risks.length()").value(1))
                .andExpect(jsonPath("$.data.risks[0].status").value("OPEN"));
        mockMvc.perform(withToken(get("/api/requirements").param("status", "CLOSED")
                        .param("search", "Cierre de requerimiento"), admin))
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].closedAt").exists());
    }

    private static String first(String json, String path) {
        return JsonPath.<java.util.List<String>>read(json, path).get(0);
    }
}

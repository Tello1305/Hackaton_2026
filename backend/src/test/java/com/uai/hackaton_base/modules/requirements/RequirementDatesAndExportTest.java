package com.uai.hackaton_base.modules.requirements;

import com.jayway.jsonpath.JsonPath;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Filtro por fecha y exportación a Excel. Las fechas se entienden en hora de Lima (UTC-5). */
class RequirementDatesAndExportTest extends RequirementTestSupport {

    @Autowired
    private JdbcTemplate jdbc;

    private void requirementCreatedAt(Integer id, String instant) {
        jdbc.update("update app.requirements set created_at = ?, updated_at = ? where id = ?",
                OffsetDateTime.parse(instant), OffsetDateTime.parse(instant), id);
    }

    private void lastProgressCreatedAt(Integer requirementId, String instant) {
        jdbc.update("""
                update app.progress_updates set created_at = ?
                where id = (select max(id) from app.progress_updates where requirement_id = ?)
                """, OffsetDateTime.parse(instant), requirementId);
    }

    private List<String> titles(String token, String... params) throws Exception {
        MockHttpServletRequestBuilder request = get("/api/requirements").param("sort", "id,asc");
        for (int i = 0; i < params.length; i += 2) {
            request.param(params[i], params[i + 1]);
        }
        String body = mockMvc.perform(withToken(request, token)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.data.content[*].title");
    }

    @Test
    void elFiltroPorFechaSoloMuestraLoQueTuvoActividadEnEseRango() throws Exception {
        String admin = adminToken();
        Integer october = createRequirement(admin, "Fechas: pedido en octubre");
        Integer november = createRequirement(admin, "Fechas: pedido en noviembre");
        Integer old = createRequirement(admin, "Fechas: pedido en enero con avance en noviembre");
        requirementCreatedAt(october, "2026-10-05T15:00:00Z");
        requirementCreatedAt(november, "2026-11-10T15:00:00Z");
        requirementCreatedAt(old, "2026-01-20T15:00:00Z");
        addProgress(admin, old, "Avance de noviembre", "60").andExpect(status().isOk());
        lastProgressCreatedAt(old, "2026-11-12T15:00:00Z");

        // Noviembre: el pedido de noviembre y el antiguo que recibió un avance en noviembre
        assertThat(titles(admin, "search", "Fechas:", "from", "2026-11-01", "to", "2026-11-30"))
                .containsExactly("Fechas: pedido en noviembre", "Fechas: pedido en enero con avance en noviembre");
        assertThat(titles(admin, "search", "Fechas:", "from", "2026-10-01", "to", "2026-10-31"))
                .containsExactly("Fechas: pedido en octubre");
        // Solo "desde" o solo "hasta" también valen
        assertThat(titles(admin, "search", "Fechas:", "from", "2026-11-11"))
                .containsExactly("Fechas: pedido en enero con avance en noviembre");
        assertThat(titles(admin, "search", "Fechas:", "to", "2026-01-31"))
                .containsExactly("Fechas: pedido en enero con avance en noviembre");
        assertThat(titles(admin, "search", "Fechas:", "from", "2026-12-01", "to", "2026-12-05")).isEmpty();

        // Seguimiento: avances registrados en el rango
        mockMvc.perform(withToken(get("/api/progress").param("from", "2026-11-12").param("to", "2026-11-12"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].description").value("Avance de noviembre"))
                .andExpect(jsonPath("$.data.content[0].requirementTitle")
                        .value("Fechas: pedido en enero con avance en noviembre"));
        mockMvc.perform(withToken(get("/api/progress").param("from", "2026-11-13").param("to", "2026-11-30"), admin))
                .andExpect(jsonPath("$.data.content.length()").value(0));
    }

    @Test
    void unDiaEmpiezaYTerminaEnHoraDeLima() throws Exception {
        String admin = adminToken();
        Integer id = createRequirement(admin, "Zona: registrado de noche");
        // Las 03:00 UTC del día 10 son las 22:00 del día 9 en Lima
        requirementCreatedAt(id, "2026-09-10T03:00:00Z");

        assertThat(titles(admin, "search", "Zona:", "from", "2026-09-09", "to", "2026-09-09")).hasSize(1);
        assertThat(titles(admin, "search", "Zona:", "from", "2026-09-10", "to", "2026-09-10")).isEmpty();
    }

    @Test
    void rechazaUnRangoAlRevesOUnaFechaMalEscrita() throws Exception {
        String admin = adminToken();
        mockMvc.perform(withToken(get("/api/requirements").param("from", "2026-12-10").param("to", "2026-12-01"), admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La fecha inicial no puede ser posterior a la fecha final"));
        mockMvc.perform(withToken(get("/api/requirements").param("from", "10/12/2026"), admin))
                .andExpect(status().isBadRequest());
    }

    @Test
    void elExcelTraeLosMismosDatosQueLaPantalla() throws Exception {
        String admin = adminToken();
        Integer first = createRequirement(admin, "Excel: carga masiva");
        Integer second = createRequirement(admin, "Excel: cierre de caja");
        createRequirement(admin, "Otro tema que no se exporta");
        addProgress(admin, first, "Carga de 500 filas probada", "35",
                file("captura.png", "image/png", "imagen".getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isOk());
        addProgress(admin, first, "=SUMA(A1:A9) no debe ejecutarse", "70").andExpect(status().isOk());
        addRisk(admin, first, "Archivos con formato distinto").andExpect(status().isOk());
        addProgress(admin, second, "Terminado", "100").andExpect(status().isOk());
        mockMvc.perform(json(withToken(post("/api/requirements/" + second + "/close"), admin), """
                {"note": "Conforme"}
                """)).andExpect(status().isOk());

        byte[] bytes = mockMvc.perform(withToken(get("/api/requirements/export").param("search", "Excel:"), admin))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertThat(workbook.getNumberOfSheets()).isEqualTo(5);
            // La portada va primero, con las cifras del conjunto
            Sheet summary = workbook.getSheetAt(0);
            assertThat(summary.getSheetName()).isEqualTo("Resumen");
            List<String> labels = new ArrayList<>();
            summary.forEach(row -> {
                if (row.getCell(1) != null) {
                    labels.add(row.getCell(1).getStringCellValue());
                }
            });
            assertThat(labels).contains("Generado por", "Requerimientos", "Avances con evidencia (foto o video)", "Riesgos abiertos");

            Sheet requirements = workbook.getSheet("Requerimientos");
            assertThat(rowsOf(requirements)).isEqualTo(2);
            Row firstRow = requirements.getRow(1);
            assertThat(firstRow.getCell(0).getStringCellValue()).isEqualTo("REQ-%03d".formatted(first));
            assertThat(firstRow.getCell(1).getStringCellValue()).isEqualTo("Excel: carga masiva");
            assertThat(firstRow.getCell(3).getStringCellValue()).isEqualTo("Alta");
            assertThat(firstRow.getCell(4).getStringCellValue()).isEqualTo("En progreso");
            assertThat(firstRow.getCell(5).getNumericCellValue()).isEqualTo(70);
            assertThat(firstRow.getCell(6).getNumericCellValue()).isEqualTo(1);
            assertThat(firstRow.getCell(8).getStringCellValue()).isEqualTo("Administrador");
            // Las fechas son fechas de verdad, del día de hoy
            assertThat(firstRow.getCell(9).getLocalDateTimeCellValue()).isAfter(LocalDateTime.now().minusDays(2));
            Row closedRow = requirements.getRow(2);
            assertThat(closedRow.getCell(4).getStringCellValue()).isEqualTo("Cerrado");
            assertThat(closedRow.getCell(5).getNumericCellValue()).isEqualTo(100);
            assertThat(closedRow.getCell(11).getLocalDateTimeCellValue()).isNotNull();
            assertThat(closedRow.getCell(12).getStringCellValue()).isEqualTo("Administrador");
            assertThat(closedRow.getCell(13).getStringCellValue()).isEqualTo("Conforme");
            // Cerrado por el equipo, todavía sin la conformidad del cliente
            assertThat(requirements.getRow(0).getCell(15).getStringCellValue()).isEqualTo("Conformidad del cliente");
            assertThat(closedRow.getCell(15).getStringCellValue()).isEqualTo("Pendiente");
            assertThat(firstRow.getCell(15).getStringCellValue()).isEmpty();

            // Cada avance sale con su requerimiento y el enlace a su evidencia
            Sheet updates = workbook.getSheet("Avances");
            assertThat(rowsOf(updates)).isEqualTo(3);
            assertThat(column(updates, 1)).containsExactly(
                    "REQ-%03d".formatted(first), "REQ-%03d".formatted(first), "REQ-%03d".formatted(second));
            assertThat(updates.getRow(1).getCell(3).getNumericCellValue()).isEqualTo(35);
            assertThat(updates.getRow(1).getCell(6).getNumericCellValue()).isEqualTo(1);
            assertThat(updates.getRow(1).getCell(7).getStringCellValue()).matches("http://localhost/api/files/[0-9a-f-]{36}");
            // Un texto que parece fórmula queda como texto
            assertThat(updates.getRow(2).getCell(4).getCellType().name()).isEqualTo("STRING");
            assertThat(updates.getRow(2).getCell(4).getStringCellValue()).startsWith("'=SUMA");

            Sheet risks = workbook.getSheet("Riesgos");
            assertThat(rowsOf(risks)).isEqualTo(1);
            assertThat(risks.getRow(1).getCell(2).getStringCellValue()).isEqualTo("Archivos con formato distinto");
            assertThat(risks.getRow(1).getCell(3).getStringCellValue()).isEqualTo("Alto");
            assertThat(risks.getRow(1).getCell(4).getStringCellValue()).isEqualTo("Abierto");

            Sheet activity = workbook.getSheet("Actividad por día");
            assertThat(rowsOf(activity)).isEqualTo(1);
            assertThat(activity.getRow(1).getCell(1).getNumericCellValue()).isEqualTo(3);
            assertThat(activity.getRow(1).getCell(2).getNumericCellValue()).isEqualTo(2);
        }
    }

    @Test
    void elExcelRespetaElFiltroPorFecha() throws Exception {
        String admin = adminToken();
        Integer inside = createRequirement(admin, "Rango: dentro");
        Integer outside = createRequirement(admin, "Rango: fuera");
        requirementCreatedAt(inside, "2026-08-10T15:00:00Z");
        requirementCreatedAt(outside, "2026-07-10T15:00:00Z");
        addProgress(admin, inside, "Avance de agosto", "20").andExpect(status().isOk());
        lastProgressCreatedAt(inside, "2026-08-11T15:00:00Z");
        addProgress(admin, inside, "Avance posterior al rango", "90").andExpect(status().isOk());

        byte[] bytes = mockMvc.perform(withToken(get("/api/requirements/export")
                        .param("search", "Rango:").param("from", "2026-08-01").param("to", "2026-08-31"), admin))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertThat(column(workbook.getSheet("Requerimientos"), 1)).containsExactly("Rango: dentro");
            assertThat(column(workbook.getSheet("Avances"), 4)).containsExactly("Avance de agosto");
            // La hora se escribe en hora de Lima: 15:00 UTC son las 10:00
            assertThat(workbook.getSheet("Avances").getRow(1).getCell(0).getLocalDateTimeCellValue())
                    .isEqualTo(LocalDateTime.parse("2026-08-11T10:00:00"));
        }
    }

    @Test
    void unExcelSinResultadosSeAbreIgual() throws Exception {
        byte[] bytes = mockMvc.perform(withToken(get("/api/requirements/export")
                        .param("search", "nada-coincide-con-esto"), adminToken()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertThat(rowsOf(workbook.getSheet("Requerimientos"))).isZero();
            assertThat(workbook.getSheet("Requerimientos").getRow(0).getCell(0).getStringCellValue()).isEqualTo("Código");
        }
    }

    /** Filas de datos, sin contar la de títulos. */
    private static int rowsOf(Sheet sheet) {
        return sheet.getLastRowNum();
    }

    private static List<String> column(Sheet sheet, int index) {
        List<String> values = new ArrayList<>();
        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            values.add(sheet.getRow(i).getCell(index).getStringCellValue());
        }
        return values;
    }
}

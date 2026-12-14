package com.uai.hackaton_base.modules.requirements.application;

import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.modules.projects.application.ProjectAccessService;
import com.uai.hackaton_base.modules.requirements.application.dto.RequirementFilter;
import com.uai.hackaton_base.modules.requirements.domain.Evidence;
import com.uai.hackaton_base.modules.requirements.domain.Priority;
import com.uai.hackaton_base.modules.requirements.domain.ProgressUpdate;
import com.uai.hackaton_base.modules.requirements.domain.Requirement;
import com.uai.hackaton_base.modules.requirements.domain.RequirementStatus;
import com.uai.hackaton_base.modules.requirements.domain.Risk;
import com.uai.hackaton_base.modules.requirements.domain.RiskLevel;
import com.uai.hackaton_base.modules.requirements.domain.RiskStatus;
import com.uai.hackaton_base.modules.requirements.infrastructure.ProgressUpdateRepository;
import com.uai.hackaton_base.modules.requirements.infrastructure.RequirementRepository;
import com.uai.hackaton_base.modules.requirements.infrastructure.RiskRepository;
import com.uai.hackaton_base.shared.time.DateRange;
import com.uai.hackaton_base.shared.time.DateRanges;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.ComparisonOperator;
import org.apache.poi.ss.usermodel.ConditionalFormattingThreshold.RangeType;
import org.apache.poi.ss.usermodel.DataBarFormatting;
import org.apache.poi.ss.usermodel.ConditionalFormattingRule;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Footer;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.PatternFormatting;
import org.apache.poi.ss.usermodel.PrintSetup;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.SheetConditionalFormatting;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Genera el Excel de seguimiento con los mismos filtros que la pantalla, para que ambos muestren lo mismo.
 * Hojas: Requerimientos, Avances, Riesgos y Actividad por día.
 */
@Service
@RequiredArgsConstructor
public class RequirementExportService {

    private final RequirementRepository requirementRepository;
    private final ProgressUpdateRepository progressUpdateRepository;
    private final RiskRepository riskRepository;
    private final RequirementService requirementService;
    private final ProjectAccessService projectAccess;
    private final DateRanges dateRanges;

    /**
     * @param filesBaseUrl dirección pública del backend (por ejemplo http://localhost:8080),
     *                     para que los enlaces a las evidencias se puedan abrir desde el Excel
     */
    @Transactional(readOnly = true)
    public byte[] export(RequirementFilter filter, String filesBaseUrl, User currentUser) {
        DateRange range = dateRanges.of(filter.from(), filter.to());

        // Solo sale lo de los proyectos que la persona puede ver
        Set<Long> projectIds = projectAccess.scope(currentUser, filter.projectId());
        List<Requirement> requirements = projectIds.isEmpty() ? List.of() : requirementRepository.findAll(
                RequirementSpecifications.matching(filter, range, projectIds, RequirementAccess.ownerLimit(currentUser)), Sort.by("id"));
        List<Long> ids = requirements.stream().map(Requirement::getId).toList();

        List<ProgressUpdate> updates = ids.isEmpty() ? List.of() : progressUpdateRepository
                .findByRequirementIdInAndCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtAscIdAsc(
                        ids, range.start(), range.end());
        List<Risk> risks = ids.isEmpty() ? List.of()
                : riskRepository.findByRequirementIdInOrderByCreatedAtAscIdAsc(ids);

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Styles styles = new Styles(workbook);
            // La portada va primero: quién lo generó, con qué filtros y las cifras del conjunto
            writeSummary(workbook, styles, filter, currentUser, requirements, updates, risks);
            writeRequirements(workbook, styles, requirements, risks);
            writeUpdates(workbook, styles, updates, filesBaseUrl);
            writeRisks(workbook, styles, risks);
            writeActivity(workbook, styles, updates);
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException("No se pudo generar el Excel", ex);
        }
    }

    // ---------------------------------------------------------------- Portada

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DAY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /** Hoja "Resumen": el encabezado del documento, cómo se generó y las cifras principales. */
    private void writeSummary(Workbook workbook, Styles styles, RequirementFilter filter, User currentUser,
                              List<Requirement> requirements, List<ProgressUpdate> updates, List<Risk> risks) {
        Sheet sheet = workbook.createSheet("Resumen");
        sheet.setDisplayGridlines(false);
        sheet.setColumnWidth(0, 3 * 256);
        sheet.setColumnWidth(1, 38 * 256);
        sheet.setColumnWidth(2, 46 * 256);
        sheet.setColumnWidth(3, 3 * 256);
        tabColor(sheet, Styles.BRAND);

        int rowIndex = 1;
        Row title = sheet.createRow(rowIndex++);
        title.setHeightInPoints(34);
        band(title, "BOSS · Trazabilidad de requerimientos", styles.title);
        Row subtitle = sheet.createRow(rowIndex++);
        subtitle.setHeightInPoints(22);
        band(subtitle, "Requerimientos, avances, riesgos y conformidad del cliente", styles.subtitle);
        rowIndex++;

        rowIndex = section(sheet, styles, rowIndex, "Cómo se generó");
        rowIndex = pair(sheet, styles, rowIndex, "Fecha de generación", LocalDateTime.now(dateRanges.zone()).format(DAY_TIME) + " (hora de Lima)");
        rowIndex = pair(sheet, styles, rowIndex, "Generado por", currentUser.getName());
        rowIndex = pair(sheet, styles, rowIndex, "Periodo", periodOf(filter));
        rowIndex = pair(sheet, styles, rowIndex, "Filtros", filtersOf(filter));
        rowIndex++;

        List<Requirement> open = requirements.stream().filter(requirement -> !requirement.isClosed()).toList();
        long openRisks = risks.stream().filter(risk -> risk.getStatus() == RiskStatus.OPEN && !risk.getRequirement().isClosed()).count();
        long withEvidence = updates.stream().filter(update -> !update.getEvidences().isEmpty()).count();
        rowIndex = section(sheet, styles, rowIndex, "Cifras");
        rowIndex = figure(sheet, styles, rowIndex, "Requerimientos", requirements.size());
        rowIndex = figure(sheet, styles, rowIndex, "Pendientes", count(requirements, RequirementStatus.PENDING));
        rowIndex = figure(sheet, styles, rowIndex, "En progreso", count(requirements, RequirementStatus.IN_PROGRESS));
        rowIndex = figure(sheet, styles, rowIndex, "Cerrados que esperan la conformidad del cliente",
                requirements.stream().filter(Requirement::isAwaitingApproval).count());
        rowIndex = figure(sheet, styles, rowIndex, "Cerrados con la conformidad del cliente",
                requirements.stream().filter(requirement -> requirement.getApprovedAt() != null).count());
        rowIndex = pair(sheet, styles, rowIndex, "Avance promedio de lo que sigue abierto",
                Math.round(open.stream().mapToInt(Requirement::getProgress).average().orElse(0)) + " %");
        rowIndex = figure(sheet, styles, rowIndex, "Avances registrados en el periodo", updates.size());
        rowIndex = pair(sheet, styles, rowIndex, "Avances con evidencia (foto o video)",
                updates.isEmpty() ? "Sin avances" : Math.round(100.0 * withEvidence / updates.size()) + " %  (" + withEvidence + " de " + updates.size() + ")");
        rowIndex = figure(sheet, styles, rowIndex, "Riesgos abiertos", openRisks);
        rowIndex++;

        rowIndex = section(sheet, styles, rowIndex, "Contenido");
        rowIndex = pair(sheet, styles, rowIndex, "Requerimientos", "Uno por fila: prioridad, estado, avance, riesgos, cierre y conformidad");
        rowIndex = pair(sheet, styles, rowIndex, "Avances", "Cada avance del periodo, con el enlace a sus evidencias");
        rowIndex = pair(sheet, styles, rowIndex, "Riesgos", "Los riesgos de esos requerimientos, abiertos y mitigados");
        pair(sheet, styles, rowIndex, "Actividad por día", "Avances y requerimientos con cambios en cada fecha");

        PrintSetup print = sheet.getPrintSetup();
        print.setPaperSize(PrintSetup.A4_PAPERSIZE);
        sheet.setFitToPage(true);
        print.setFitWidth((short) 1);
        print.setFitHeight((short) 1);
        sheet.setHorizontallyCenter(true);
        footer(sheet);
    }

    /** Una franja de color que ocupa el ancho del contenido (columnas B y C). */
    private static void band(Row row, String value, CellStyle style) {
        Cell cell = row.createCell(1);
        cell.setCellValue(value);
        cell.setCellStyle(style);
        row.createCell(2).setCellStyle(style);
        row.getSheet().addMergedRegion(new CellRangeAddress(row.getRowNum(), row.getRowNum(), 1, 2));
    }

    private static int section(Sheet sheet, Styles styles, int rowIndex, String name) {
        Row row = sheet.createRow(rowIndex);
        row.setHeightInPoints(20);
        band(row, name, styles.section);
        return rowIndex + 1;
    }

    private static int pair(Sheet sheet, Styles styles, int rowIndex, String label, String value) {
        Row row = sheet.createRow(rowIndex);
        Cell name = row.createCell(1);
        name.setCellValue(label);
        name.setCellStyle(styles.label);
        Cell content = row.createCell(2);
        content.setCellValue(value);
        content.setCellStyle(styles.value);
        return rowIndex + 1;
    }

    private static int figure(Sheet sheet, Styles styles, int rowIndex, String label, long value) {
        Row row = sheet.createRow(rowIndex);
        Cell name = row.createCell(1);
        name.setCellValue(label);
        name.setCellStyle(styles.label);
        Cell content = row.createCell(2);
        content.setCellValue(value);
        content.setCellStyle(styles.figure);
        return rowIndex + 1;
    }

    private static String periodOf(RequirementFilter filter) {
        if (filter.from() == null && filter.to() == null) {
            return "Todo el historial";
        }
        if (filter.from() == null) {
            return "Hasta el " + filter.to().format(DAY);
        }
        if (filter.to() == null) {
            return "Desde el " + filter.from().format(DAY);
        }
        return "Del " + filter.from().format(DAY) + " al " + filter.to().format(DAY);
    }

    private static String filtersOf(RequirementFilter filter) {
        List<String> parts = new ArrayList<>();
        if (filter.status() != null) {
            parts.add("Estado: " + filter.status().getLabel());
        }
        if (Boolean.TRUE.equals(filter.awaitingApproval())) {
            parts.add("Solo los que esperan conformidad");
        }
        if (filter.priority() != null) {
            parts.add("Prioridad: " + filter.priority().getLabel());
        }
        if (filter.search() != null && !filter.search().isBlank()) {
            parts.add("Búsqueda: " + filter.search().trim());
        }
        return parts.isEmpty() ? "Ninguno: todos los requerimientos que puedes ver" : String.join(" · ", parts);
    }

    private static long count(List<Requirement> requirements, RequirementStatus status) {
        return requirements.stream().filter(requirement -> requirement.getStatus() == status).count();
    }

    // ---------------------------------------------------------------- Hojas

    private void writeRequirements(Workbook workbook, Styles styles, List<Requirement> requirements, List<Risk> risks) {
        Sheet sheet = sheet(workbook, styles, "Requerimientos",
                new String[]{"Código", "Título", "Descripción", "Prioridad", "Estado", "Avance (%)", "Riesgos abiertos",
                        "Riesgos totales", "Registrado por", "Fecha de registro", "Última actualización",
                        "Fecha de cierre", "Cerrado por", "Nota de cierre", "Proyecto",
                        "Conformidad del cliente", "Fecha de conformidad", "Conformidad dada por"},
                new int[]{11, 38, 60, 11, 14, 12, 16, 15, 24, 18, 20, 18, 24, 50, 28, 24, 20, 24});

        Map<Long, Long> openRisks = requirementService.openRisksOf(requirements);
        Map<Long, Long> totalRisks = risks.stream()
                .collect(Collectors.groupingBy(risk -> risk.getRequirement().getId(), Collectors.counting()));

        int rowIndex = 1;
        for (Requirement requirement : requirements) {
            Row row = sheet.createRow(rowIndex++);
            int col = 0;
            text(row, col++, requirement.getCode(), styles.text);
            text(row, col++, requirement.getTitle(), styles.text);
            text(row, col++, requirement.getDescription(), styles.text);
            text(row, col++, requirement.getPriority().getLabel(), styles.text);
            text(row, col++, requirement.getStatus().getLabel(), styles.text);
            number(row, col++, requirement.getProgress(), styles.number);
            number(row, col++, openRisks.getOrDefault(requirement.getId(), 0L), styles.number);
            number(row, col++, totalRisks.getOrDefault(requirement.getId(), 0L), styles.number);
            text(row, col++, requirement.getCreatedBy().getName(), styles.text);
            dateTime(row, col++, requirement.getCreatedAt(), styles.dateTime);
            dateTime(row, col++, requirement.getUpdatedAt(), styles.dateTime);
            dateTime(row, col++, requirement.getClosedAt(), styles.dateTime);
            text(row, col++, requirement.getClosedBy() == null ? null : requirement.getClosedBy().getName(), styles.text);
            text(row, col++, requirement.getClosureNote(), styles.text);
            text(row, col++, projectName(requirement), styles.text);
            text(row, col++, conformityOf(requirement), styles.text);
            dateTime(row, col++, requirement.getApprovedAt(), styles.dateTime);
            text(row, col, requirement.getApprovedBy() == null ? null : requirement.getApprovedBy().getName(), styles.text);
        }
        // Lo que pide atención se ve de un vistazo: prioridad alta, estados y conformidad pendiente
        highlight(sheet, 3, rowIndex, Priority.HIGH.getLabel(), Styles.RED_SOFT);
        highlight(sheet, 4, rowIndex, RequirementStatus.CLOSED.getLabel(), Styles.GREEN_SOFT);
        highlight(sheet, 4, rowIndex, RequirementStatus.IN_PROGRESS.getLabel(), Styles.BLUE_SOFT);
        highlight(sheet, 15, rowIndex, "Pendiente", Styles.AMBER_SOFT);
        highlight(sheet, 15, rowIndex, "Conforme", Styles.GREEN_SOFT);
        progressBar(sheet, 5, rowIndex);
        stripe(sheet, rowIndex, 18);
    }

    private void writeUpdates(Workbook workbook, Styles styles, List<ProgressUpdate> updates, String filesBaseUrl) {
        Sheet sheet = sheet(workbook, styles, "Avances",
                new String[]{"Fecha", "Código", "Requerimiento", "Avance (%)", "Descripción del avance",
                        "Registrado por", "Evidencias", "Enlaces de las evidencias", "Proyecto"},
                new int[]{18, 11, 38, 12, 70, 24, 12, 70, 28});

        int rowIndex = 1;
        for (ProgressUpdate update : updates) {
            Row row = sheet.createRow(rowIndex++);
            int col = 0;
            dateTime(row, col++, update.getCreatedAt(), styles.dateTime);
            text(row, col++, update.getRequirement().getCode(), styles.text);
            text(row, col++, update.getRequirement().getTitle(), styles.text);
            number(row, col++, update.getPercent(), styles.number);
            text(row, col++, update.getDescription(), styles.text);
            text(row, col++, update.getAuthor().getName(), styles.text);
            number(row, col++, update.getEvidences().size(), styles.number);
            text(row, col++, update.getEvidences().stream()
                    .map(evidence -> linkOf(evidence, filesBaseUrl))
                    .collect(Collectors.joining("\n")), styles.text);
            text(row, col, projectName(update.getRequirement()), styles.text);
        }
        progressBar(sheet, 3, rowIndex);
        stripe(sheet, rowIndex, 9);
    }

    private void writeRisks(Workbook workbook, Styles styles, List<Risk> risks) {
        Sheet sheet = sheet(workbook, styles, "Riesgos",
                new String[]{"Código", "Requerimiento", "Riesgo", "Nivel", "Estado", "Mitigación",
                        "Registrado por", "Fecha de registro", "Fecha de mitigación", "Proyecto"},
                new int[]{11, 38, 60, 10, 12, 60, 24, 18, 20, 28});

        int rowIndex = 1;
        for (Risk risk : risks) {
            Row row = sheet.createRow(rowIndex++);
            int col = 0;
            text(row, col++, risk.getRequirement().getCode(), styles.text);
            text(row, col++, risk.getRequirement().getTitle(), styles.text);
            text(row, col++, risk.getDescription(), styles.text);
            text(row, col++, risk.getLevel().getLabel(), styles.text);
            text(row, col++, risk.getStatus().getLabel(), styles.text);
            text(row, col++, risk.getMitigation(), styles.text);
            text(row, col++, risk.getCreatedBy().getName(), styles.text);
            dateTime(row, col++, risk.getCreatedAt(), styles.dateTime);
            dateTime(row, col++, risk.getMitigatedAt(), styles.dateTime);
            text(row, col, projectName(risk.getRequirement()), styles.text);
        }
        highlight(sheet, 3, rowIndex, RiskLevel.HIGH.getLabel(), Styles.RED_SOFT);
        highlight(sheet, 4, rowIndex, RiskStatus.OPEN.getLabel(), Styles.AMBER_SOFT);
        highlight(sheet, 4, rowIndex, RiskStatus.MITIGATED.getLabel(), Styles.GREEN_SOFT);
        stripe(sheet, rowIndex, 10);
    }

    /** Cuántos avances hubo cada día. Los días con más cambios se ven más oscuros (mapa de calor). */
    private void writeActivity(Workbook workbook, Styles styles, List<ProgressUpdate> updates) {
        Sheet sheet = sheet(workbook, styles, "Actividad por día",
                new String[]{"Fecha", "Avances registrados", "Requerimientos con cambios"},
                new int[]{14, 20, 28});

        Map<LocalDate, Integer> updatesPerDay = new TreeMap<>();
        Map<LocalDate, Set<Long>> requirementsPerDay = new TreeMap<>();
        for (ProgressUpdate update : updates) {
            LocalDate day = update.getCreatedAt().atZone(dateRanges.zone()).toLocalDate();
            updatesPerDay.merge(day, 1, Integer::sum);
            requirementsPerDay.computeIfAbsent(day, key -> new HashSet<>()).add(update.getRequirement().getId());
        }

        int rowIndex = 1;
        for (Map.Entry<LocalDate, Integer> entry : updatesPerDay.entrySet()) {
            Row row = sheet.createRow(rowIndex++);
            Cell date = row.createCell(0);
            date.setCellValue(entry.getKey());
            date.setCellStyle(styles.date);
            number(row, 1, entry.getValue(), styles.number);
            number(row, 2, requirementsPerDay.get(entry.getKey()).size(), styles.number);
        }
        if (rowIndex > 1) {
            SheetConditionalFormatting formatting = sheet.getSheetConditionalFormatting();
            ConditionalFormattingRule scale = formatting.createConditionalFormattingColorScaleRule();
            formatting.addConditionalFormatting(
                    new CellRangeAddress[]{new CellRangeAddress(1, rowIndex - 1, 1, 2)}, scale);
        }
    }

    // ---------------------------------------------------------------- Celdas

    /** Crea una hoja con la fila de títulos fija, filtros y anchos de columna (en caracteres). */
    /** Cómo está la conformidad del cliente: solo aplica a los requerimientos que el equipo ya cerró. */
    private static String conformityOf(Requirement requirement) {
        if (!requirement.isClosed()) {
            return null;
        }
        return requirement.getApprovedAt() == null ? "Pendiente" : "Conforme";
    }

    private Sheet sheet(Workbook workbook, Styles styles, String name, String[] headers, int[] widths) {
        Sheet sheet = workbook.createSheet(name);
        Row header = sheet.createRow(0);
        header.setHeightInPoints(26);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(styles.header);
            sheet.setColumnWidth(i, widths[i] * 256);
        }
        sheet.createFreezePane(0, 1);
        sheet.setAutoFilter(new CellRangeAddress(0, 0, 0, headers.length - 1));
        tabColor(sheet, Styles.BRAND_SOFT);

        // Al imprimir: apaisado, todas las columnas en el ancho de la hoja y los títulos repetidos en cada página
        PrintSetup print = sheet.getPrintSetup();
        print.setPaperSize(PrintSetup.A4_PAPERSIZE);
        print.setLandscape(true);
        sheet.setFitToPage(true);
        print.setFitWidth((short) 1);
        print.setFitHeight((short) 0);
        sheet.setRepeatingRows(new CellRangeAddress(0, 0, 0, headers.length - 1));
        footer(sheet);
        return sheet;
    }

    /** Pie de página al imprimir: de qué documento es y qué página. */
    private static void footer(Sheet sheet) {
        Footer footer = sheet.getFooter();
        footer.setLeft("BOSS · Trazabilidad de requerimientos");
        footer.setCenter("&A");
        footer.setRight("Página &P de &N");
    }

    private static void tabColor(Sheet sheet, XSSFColor color) {
        ((XSSFSheet) sheet).setTabColor(color);
    }

    /** Filas alternas con un fondo suave, para seguir cada fila con la vista. Va después de los demás resaltados. */
    private static void stripe(Sheet sheet, int rowsEnd, int columns) {
        if (rowsEnd <= 1) {
            return;
        }
        SheetConditionalFormatting formatting = sheet.getSheetConditionalFormatting();
        ConditionalFormattingRule rule = formatting.createConditionalFormattingRule("MOD(ROW(),2)=1");
        PatternFormatting fill = rule.createPatternFormatting();
        fill.setFillBackgroundColor(Styles.STRIPE);
        fill.setFillPattern(PatternFormatting.SOLID_FOREGROUND);
        formatting.addConditionalFormatting(new CellRangeAddress[]{new CellRangeAddress(1, rowsEnd - 1, 0, columns - 1)}, rule);
    }

    /** Barra dentro de la celda proporcional al porcentaje (de 0 a 100): el avance se ve sin leer el número. */
    private static void progressBar(Sheet sheet, int column, int rowsEnd) {
        if (rowsEnd <= 1) {
            return;
        }
        SheetConditionalFormatting formatting = sheet.getSheetConditionalFormatting();
        ConditionalFormattingRule rule = formatting.createConditionalFormattingRule(Styles.BAR);
        DataBarFormatting bar = rule.getDataBarFormatting();
        bar.getMinThreshold().setRangeType(RangeType.NUMBER);
        bar.getMinThreshold().setValue(0d);
        bar.getMaxThreshold().setRangeType(RangeType.NUMBER);
        bar.getMaxThreshold().setValue(100d);
        formatting.addConditionalFormatting(new CellRangeAddress[]{new CellRangeAddress(1, rowsEnd - 1, column, column)}, rule);
    }

    private void text(Row row, int column, String value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellStyle(style);
        if (value != null) {
            // Un texto que empieza por = + - @ se guarda como texto, nunca como fórmula
            cell.setCellValue(value.matches("^[=+\\-@\\t\\r].*") ? "'" + value : value);
        }
    }

    private void number(Row row, int column, long value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellStyle(style);
        cell.setCellValue(value);
    }

    /** Fecha y hora en la zona horaria del negocio, como fecha real de Excel (se puede ordenar y filtrar). */
    private void dateTime(Row row, int column, Instant value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellStyle(style);
        if (value != null) {
            cell.setCellValue(LocalDateTime.ofInstant(value, dateRanges.zone()));
        }
    }

    /** Pinta las celdas de una columna cuyo texto coincide con el valor indicado. */
    private void highlight(Sheet sheet, int column, int rowsEnd, String value, XSSFColor color) {
        if (rowsEnd <= 1) {
            return;
        }
        SheetConditionalFormatting formatting = sheet.getSheetConditionalFormatting();
        ConditionalFormattingRule rule = formatting.createConditionalFormattingRule(
                ComparisonOperator.EQUAL, "\"" + value + "\"");
        PatternFormatting fill = rule.createPatternFormatting();
        fill.setFillBackgroundColor(color);
        fill.setFillPattern(PatternFormatting.SOLID_FOREGROUND);
        formatting.addConditionalFormatting(
                new CellRangeAddress[]{new CellRangeAddress(1, rowsEnd - 1, column, column)}, rule);
    }

    private static String projectName(Requirement requirement) {
        return requirement.getProject() == null ? null : requirement.getProject().getName();
    }

    private static String linkOf(Evidence evidence, String filesBaseUrl) {
        return evidence.isExternal() ? evidence.getExternalUrl() : filesBaseUrl + "/api/files/" + evidence.getId();
    }

    /** Estilos del libro, con los colores de BOSS. Se crean una sola vez y se reutilizan en todas las celdas. */
    private static final class Styles {
        static final XSSFColor BRAND = color(0x0A, 0x1B, 0x9F);
        static final XSSFColor BRAND_SOFT = color(0xDF, 0xE5, 0xFC);
        static final XSSFColor BAR = color(0x2A, 0x4B, 0xE6);
        static final XSSFColor STRIPE = color(0xF3, 0xF5, 0xFB);
        static final XSSFColor LINE = color(0xD8, 0xDD, 0xEA);
        static final XSSFColor INK = color(0x10, 0x14, 0x2E);
        static final XSSFColor MUTED = color(0x59, 0x60, 0x79);
        static final XSSFColor RED_SOFT = color(0xFB, 0xDC, 0xD8);
        static final XSSFColor AMBER_SOFT = color(0xFB, 0xEE, 0xCB);
        static final XSSFColor GREEN_SOFT = color(0xDC, 0xEF, 0xDF);
        static final XSSFColor BLUE_SOFT = color(0xDB, 0xE8, 0xF7);

        final CellStyle header;
        final CellStyle text;
        final CellStyle number;
        final CellStyle dateTime;
        final CellStyle date;
        // Portada
        final CellStyle title;
        final CellStyle subtitle;
        final CellStyle section;
        final CellStyle label;
        final CellStyle value;
        final CellStyle figure;

        Styles(Workbook workbook) {
            header = bordered(workbook, font(workbook, 10, true, null));
            ((XSSFCellStyle) header).setFillForegroundColor(BRAND);
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            header.setVerticalAlignment(VerticalAlignment.CENTER);
            header.setWrapText(true);

            XSSFFont body = font(workbook, 10, false, INK);
            text = bordered(workbook, body);
            text.setWrapText(true);
            text.setVerticalAlignment(VerticalAlignment.TOP);

            number = bordered(workbook, body);
            number.setVerticalAlignment(VerticalAlignment.TOP);
            number.setAlignment(HorizontalAlignment.RIGHT);

            dateTime = bordered(workbook, body);
            dateTime.setVerticalAlignment(VerticalAlignment.TOP);
            dateTime.setAlignment(HorizontalAlignment.LEFT);
            dateTime.setDataFormat(workbook.createDataFormat().getFormat("dd/mm/yyyy hh:mm"));

            date = bordered(workbook, body);
            date.setVerticalAlignment(VerticalAlignment.TOP);
            date.setAlignment(HorizontalAlignment.LEFT);
            date.setDataFormat(workbook.createDataFormat().getFormat("dd/mm/yyyy"));

            title = workbook.createCellStyle();
            title.setFont(font(workbook, 18, true, null));
            ((XSSFCellStyle) title).setFillForegroundColor(BRAND);
            title.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            title.setVerticalAlignment(VerticalAlignment.CENTER);
            title.setIndention((short) 1);

            subtitle = workbook.createCellStyle();
            subtitle.setFont(font(workbook, 11, false, null));
            ((XSSFCellStyle) subtitle).setFillForegroundColor(BRAND);
            subtitle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            subtitle.setVerticalAlignment(VerticalAlignment.TOP);
            subtitle.setIndention((short) 1);

            section = workbook.createCellStyle();
            section.setFont(font(workbook, 11, true, BRAND));
            ((XSSFCellStyle) section).setFillForegroundColor(BRAND_SOFT);
            section.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            section.setVerticalAlignment(VerticalAlignment.CENTER);
            section.setIndention((short) 1);

            label = bordered(workbook, font(workbook, 10, false, MUTED));
            label.setVerticalAlignment(VerticalAlignment.TOP);
            label.setWrapText(true);
            label.setIndention((short) 1);

            value = bordered(workbook, font(workbook, 10, false, INK));
            value.setVerticalAlignment(VerticalAlignment.TOP);
            value.setWrapText(true);
            value.setIndention((short) 1);

            figure = bordered(workbook, font(workbook, 11, true, INK));
            figure.setVerticalAlignment(VerticalAlignment.TOP);
            figure.setAlignment(HorizontalAlignment.LEFT);
            figure.setIndention((short) 1);
        }

        private static XSSFColor color(int red, int green, int blue) {
            return new XSSFColor(new byte[]{(byte) red, (byte) green, (byte) blue}, null);
        }

        /** @param color color del texto; vacío = blanco (para los fondos de color) */
        private static XSSFFont font(Workbook workbook, int size, boolean bold, XSSFColor color) {
            XSSFFont font = (XSSFFont) workbook.createFont();
            font.setFontName("Calibri");
            font.setFontHeightInPoints((short) size);
            font.setBold(bold);
            if (color == null) {
                font.setColor(IndexedColors.WHITE.getIndex());
            } else {
                font.setColor(color);
            }
            return font;
        }

        /** Una celda con una línea fina alrededor, del color de las líneas del sistema. */
        private static CellStyle bordered(Workbook workbook, Font font) {
            XSSFCellStyle style = (XSSFCellStyle) workbook.createCellStyle();
            style.setFont(font);
            style.setBorderTop(BorderStyle.THIN);
            style.setBorderBottom(BorderStyle.THIN);
            style.setBorderLeft(BorderStyle.THIN);
            style.setBorderRight(BorderStyle.THIN);
            style.setTopBorderColor(LINE);
            style.setBottomBorderColor(LINE);
            style.setLeftBorderColor(LINE);
            style.setRightBorderColor(LINE);
            return style;
        }
    }
}

package com.uai.hackaton_base.modules.requirements.application;

import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.modules.projects.application.ProjectAccessService;
import com.uai.hackaton_base.modules.requirements.application.dto.RequirementFilter;
import com.uai.hackaton_base.modules.requirements.domain.Evidence;
import com.uai.hackaton_base.modules.requirements.domain.ProgressUpdate;
import com.uai.hackaton_base.modules.requirements.domain.Requirement;
import com.uai.hackaton_base.modules.requirements.domain.Risk;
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
import org.apache.poi.ss.usermodel.ConditionalFormattingRule;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.PatternFormatting;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.SheetConditionalFormatting;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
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
        highlight(sheet, 4, rowIndex, RiskStatus.OPEN.getLabel(), IndexedColors.LIGHT_ORANGE);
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
        for (int i = 0; i < headers.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(styles.header);
            sheet.setColumnWidth(i, widths[i] * 256);
        }
        sheet.createFreezePane(0, 1);
        sheet.setAutoFilter(new CellRangeAddress(0, 0, 0, headers.length - 1));
        return sheet;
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
    private void highlight(Sheet sheet, int column, int rowsEnd, String value, IndexedColors color) {
        if (rowsEnd <= 1) {
            return;
        }
        SheetConditionalFormatting formatting = sheet.getSheetConditionalFormatting();
        ConditionalFormattingRule rule = formatting.createConditionalFormattingRule(
                ComparisonOperator.EQUAL, "\"" + value + "\"");
        PatternFormatting fill = rule.createPatternFormatting();
        fill.setFillBackgroundColor(color.getIndex());
        fill.setFillPattern(PatternFormatting.SOLID_FOREGROUND);
        formatting.addConditionalFormatting(
                new CellRangeAddress[]{new CellRangeAddress(1, rowsEnd - 1, column, column)}, rule);
    }

    private static String projectName(Requirement requirement) {
        return requirement.getProject() == null ? null : requirement.getProject().getName();
    }

    private static String linkOf(Evidence evidence, String filesBaseUrl) {
        return filesBaseUrl + "/api/files/" + evidence.getId();
    }

    /** Estilos del libro. Se crean una sola vez y se reutilizan en todas las celdas. */
    private static final class Styles {
        final CellStyle header;
        final CellStyle text;
        final CellStyle number;
        final CellStyle dateTime;
        final CellStyle date;

        Styles(Workbook workbook) {
            Font bold = workbook.createFont();
            bold.setBold(true);
            bold.setColor(IndexedColors.WHITE.getIndex());

            header = workbook.createCellStyle();
            header.setFont(bold);
            header.setFillForegroundColor(IndexedColors.DARK_TEAL.getIndex());
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            header.setVerticalAlignment(VerticalAlignment.CENTER);
            header.setBorderBottom(BorderStyle.THIN);

            text = workbook.createCellStyle();
            text.setWrapText(true);
            text.setVerticalAlignment(VerticalAlignment.TOP);

            number = workbook.createCellStyle();
            number.setVerticalAlignment(VerticalAlignment.TOP);

            dateTime = workbook.createCellStyle();
            dateTime.setVerticalAlignment(VerticalAlignment.TOP);
            dateTime.setDataFormat(workbook.createDataFormat().getFormat("dd/mm/yyyy hh:mm"));

            date = workbook.createCellStyle();
            date.setVerticalAlignment(VerticalAlignment.TOP);
            date.setDataFormat(workbook.createDataFormat().getFormat("dd/mm/yyyy"));
        }
    }
}

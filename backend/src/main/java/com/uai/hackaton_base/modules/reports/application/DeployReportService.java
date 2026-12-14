package com.uai.hackaton_base.modules.reports.application;

import com.uai.hackaton_base.modules.reports.application.dto.ReportDetailResponse;
import com.uai.hackaton_base.modules.reports.application.dto.ReportPreviewResponse;
import com.uai.hackaton_base.modules.reports.application.dto.ReportRequest;
import com.uai.hackaton_base.modules.reports.application.dto.ReportSummaryResponse;
import com.uai.hackaton_base.modules.reports.domain.DeployReport;
import com.uai.hackaton_base.modules.reports.infrastructure.DeployReportRepository;
import com.uai.hackaton_base.modules.requirements.application.dto.PersonSummary;
import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.modules.users.infrastructure.UserRepository;
import com.uai.hackaton_base.shared.exception.BadRequestException;
import com.uai.hackaton_base.shared.exception.ResourceNotFoundException;
import com.uai.hackaton_base.shared.time.DateRange;
import com.uai.hackaton_base.shared.time.DateRanges;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/**
 * Reportes de avance.
 *
 * Generar uno es un solo paso: se decide el periodo, se leen los hechos del historial, se redacta el resumen
 * (con IA si está disponible) y se guarda. Sin fechas, el periodo empieza donde terminó el reporte anterior,
 * así ningún avance queda fuera ni se cuenta dos veces.
 *
 * La espera a la IA (puede tardar varios segundos) ocurre fuera de cualquier transacción,
 * para no retener una conexión a la base de datos mientras tanto.
 */
@Service
@RequiredArgsConstructor
public class DeployReportService {

    private final DeployReportRepository reportRepository;
    private final ReportFactsService factsService;
    private final ReportWriter writer;
    private final UserRepository userRepository;
    private final DateRanges dateRanges;
    private final TransactionTemplate transaction;

    @Transactional(readOnly = true)
    public Page<ReportSummaryResponse> list(Pageable pageable) {
        return reportRepository.findAllByOrderByCreatedAtDescIdDesc(pageable).map(ReportSummaryResponse::from);
    }

    @Transactional(readOnly = true)
    public ReportDetailResponse get(Long id) {
        return detailOf(find(id));
    }

    /** Qué cubriría el reporte si se generara ahora con esas fechas. No guarda nada. */
    @Transactional(readOnly = true)
    public ReportPreviewResponse preview(LocalDate from, LocalDate to) {
        Period period = periodFor(from, to);
        ReportFacts facts = factsService.collect(period.start(), period.end());
        return new ReportPreviewResponse(period.start(), period.end(), facts.stats(), facts.hasActivity(), writer.aiAvailable());
    }

    public ReportDetailResponse generate(ReportRequest request, User currentUser) {
        Period period = periodFor(request.from(), request.to());
        ReportFacts facts = factsService.collect(period.start(), period.end());
        if (!facts.hasActivity()) {
            throw new BadRequestException(request.from() == null && request.to() == null
                    ? "No hay actividad nueva desde el último reporte"
                    : "No hay actividad en esas fechas");
        }

        Optional<String> aiSummary = writer.writeWithAi(facts);
        String name = request.name() == null || request.name().isBlank()
                ? "Reporte del " + DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(dateRanges.zone()).format(period.end())
                : request.name().trim();

        return transaction.execute(status -> {
            DeployReport report = reportRepository.saveAndFlush(DeployReport.builder()
                    .name(name)
                    .periodStart(period.start())
                    .periodEnd(period.end())
                    .summary(aiSummary.orElseGet(() -> writer.fallback(facts)))
                    .aiGenerated(aiSummary.isPresent())
                    .updatesCount(facts.stats().updates())
                    .requirementsCount(facts.stats().requirementsWithProgress())
                    .closedCount(facts.stats().closed())
                    .openRisksCount(facts.stats().openRisks())
                    .createdBy(userRepository.getReferenceById(currentUser.getId()))
                    .build());
            return detailOf(report, facts);
        });
    }

    /** Vuelve a redactar el resumen con la IA. Si la IA no responde, el resumen que había se conserva. */
    public ReportDetailResponse rewriteSummary(Long id) {
        DeployReport existing = find(id);
        ReportFacts facts = factsService.collect(existing.getPeriodStart(), existing.getPeriodEnd());
        String summary = writer.writeWithAi(facts).orElseThrow(() -> new BadRequestException(writer.aiAvailable()
                ? "La IA no respondió. Revisa la conexión a internet y la clave de la IA, y vuelve a intentarlo"
                : "La IA no está configurada: define ANTHROPIC_API_KEY en backend/.env y reinicia el backend"));

        return transaction.execute(status -> {
            DeployReport report = find(id);
            report.setSummary(summary);
            report.setAiGenerated(true);
            return detailOf(reportRepository.saveAndFlush(report), facts);
        });
    }

    @Transactional
    public void delete(Long id) {
        reportRepository.delete(find(id));
    }

    // ---------------------------------------------------------------- Apoyo

    private record Period(Instant start, Instant end) {
    }

    /**
     * Sin fechas: desde el final del último reporte (o desde el inicio, si es el primero) hasta ahora.
     * Con fechas: esos días completos, sin pasar de este momento.
     */
    private Period periodFor(LocalDate from, LocalDate to) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        if (from == null && to == null) {
            Instant start = reportRepository.findFirstByOrderByPeriodEndDescIdDesc()
                    .map(DeployReport::getPeriodEnd)
                    .orElse(null);
            return new Period(start, now);
        }
        DateRange range = dateRanges.of(from, to);
        Instant start = from == null ? null : range.start();
        Instant end = range.end().isAfter(now) ? now : range.end();
        if (start != null && !start.isBefore(end)) {
            throw new BadRequestException("Ese periodo todavía no ha empezado");
        }
        return new Period(start, end);
    }

    private DeployReport find(Long id) {
        return reportRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Reporte", id));
    }

    private ReportDetailResponse detailOf(DeployReport report) {
        return detailOf(report, factsService.collect(report.getPeriodStart(), report.getPeriodEnd()));
    }

    private ReportDetailResponse detailOf(DeployReport report, ReportFacts facts) {
        return new ReportDetailResponse(
                report.getId(),
                report.getName(),
                report.getPeriodStart(),
                report.getPeriodEnd(),
                report.getSummary(),
                report.isAiGenerated(),
                PersonSummary.from(report.getCreatedBy()),
                report.getCreatedAt(),
                facts.stats(),
                facts.progress(),
                facts.closed(),
                facts.created(),
                facts.openRisks());
    }
}

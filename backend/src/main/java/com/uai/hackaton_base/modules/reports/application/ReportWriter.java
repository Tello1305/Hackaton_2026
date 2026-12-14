package com.uai.hackaton_base.modules.reports.application;

import com.uai.hackaton_base.modules.ai.application.AiSettings;
import com.uai.hackaton_base.modules.reports.application.dto.ClosedRequirement;
import com.uai.hackaton_base.modules.reports.application.dto.NewRequirement;
import com.uai.hackaton_base.modules.reports.application.dto.OpenRisk;
import com.uai.hackaton_base.modules.reports.application.dto.ReportStats;
import com.uai.hackaton_base.modules.reports.application.dto.RequirementProgress;
import com.uai.hackaton_base.modules.requirements.application.dto.ProgressUpdateResponse;
import com.uai.hackaton_base.shared.time.DateRanges;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Redacta el resumen de un reporte.
 *
 * La IA solo redacta: recibe los hechos ya leídos de la base de datos y los cuenta con claridad para el cliente.
 * Las cifras y el detalle del reporte nunca salen de la IA. Si la IA no está configurada, tarda demasiado
 * o falla, se usa un resumen automático: el reporte siempre se genera.
 *
 * Las instrucciones de redacción están en src/main/resources/prompts/reporte.txt.
 */
@Slf4j
@Service
public class ReportWriter {

    /** Tiempo máximo que se espera a la IA antes de usar el resumen automático. */
    private static final long AI_TIMEOUT_SECONDS = 60;
    private static final int MAX_UPDATE_CHARS = 500;
    private static final int MAX_UPDATES_IN_PROMPT = 80;
    private static final int MAX_SUMMARY_CHARS = 6000;

    private final ChatClient chatClient;
    private final AiSettings aiSettings;
    private final DateTimeFormatter dateTime;

    public ReportWriter(
            ChatClient.Builder chatClientBuilder,
            AiSettings aiSettings,
            DateRanges dateRanges,
            @Value("classpath:prompts/reporte.txt") Resource instructions
    ) {
        this.aiSettings = aiSettings;
        this.dateTime = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(dateRanges.zone());
        // Sin herramientas ni memoria: esta IA solo lee los hechos y escribe un texto
        this.chatClient = chatClientBuilder.defaultSystem(instructions).build();
    }

    public boolean aiAvailable() {
        return aiSettings.status().configured();
    }

    /** Devuelve el resumen redactado por la IA, o vacío si no se pudo (para usar entonces {@link #fallback}). */
    public Optional<String> writeWithAi(ReportFacts facts) {
        if (!aiAvailable()) {
            return Optional.empty();
        }
        String factsText = describe(facts);
        CompletableFuture<String> call = CompletableFuture.supplyAsync(
                // Se envía como mensaje ya armado: así un texto con llaves { } no se confunde con una plantilla
                () -> chatClient.prompt().messages(new UserMessage(factsText)).call().content());
        try {
            String summary = call.get(AI_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (summary == null || summary.isBlank()) {
                return Optional.empty();
            }
            String clean = summary.strip();
            return Optional.of(clean.length() > MAX_SUMMARY_CHARS ? clean.substring(0, MAX_SUMMARY_CHARS) : clean);
        } catch (TimeoutException ex) {
            call.cancel(true);
            log.warn("La IA tardó más de {} s en redactar el reporte: se usa el resumen automático", AI_TIMEOUT_SECONDS);
        } catch (ExecutionException ex) {
            log.warn("La IA no pudo redactar el reporte: se usa el resumen automático. Causa: {}", String.valueOf(ex.getCause()));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
        return Optional.empty();
    }

    /** Resumen automático, sin IA: las cifras del periodo en frases cortas. */
    public String fallback(ReportFacts facts) {
        ReportStats stats = facts.stats();
        StringBuilder text = new StringBuilder();
        if (stats.updates() == 0) {
            text.append("En este periodo no se registraron avances.");
        } else {
            text.append("En este periodo se %s %s en %s.".formatted(
                    stats.updates() == 1 ? "registró" : "registraron",
                    count(stats.updates(), "avance", "avances"),
                    count(stats.requirementsWithProgress(), "requerimiento", "requerimientos")));
        }
        if (stats.closed() > 0) {
            text.append(" Se %s %s.".formatted(stats.closed() == 1 ? "cerró" : "cerraron",
                    count(stats.closed(), "requerimiento", "requerimientos")));
        }
        if (stats.created() > 0) {
            text.append(" Se %s %s.".formatted(stats.created() == 1 ? "registró" : "registraron",
                    count(stats.created(), "requerimiento nuevo", "requerimientos nuevos")));
        }
        text.append(stats.openRisks() == 0
                ? " No quedan riesgos abiertos."
                : " %s %s.".formatted(stats.openRisks() == 1 ? "Queda" : "Quedan",
                        count(stats.openRisks(), "riesgo abierto", "riesgos abiertos")));
        for (RequirementProgress item : facts.progress()) {
            text.append("\n- %s %s: %s".formatted(item.code(), item.title(), movement(item)));
        }
        return text.toString();
    }

    /** Los hechos del periodo en texto, tal como se le entregan a la IA. */
    String describe(ReportFacts facts) {
        StringBuilder text = new StringBuilder();
        text.append("PROYECTO: ").append(facts.project().name());
        if (facts.project().client() != null) {
            text.append(" (cliente: ").append(facts.project().client()).append(")");
        }
        text.append("\n");
        text.append("PERIODO: ")
                .append(facts.periodStart() == null ? "desde el inicio del proyecto" : "desde el " + format(facts.periodStart()))
                .append(" hasta el ").append(format(facts.periodEnd())).append("\n");

        text.append("\nAVANCES POR REQUERIMIENTO:\n");
        if (facts.progress().isEmpty()) {
            text.append("(ninguno)\n");
        }
        int written = 0;
        int omitted = 0;
        for (RequirementProgress item : facts.progress()) {
            text.append("* %s \"%s\" (prioridad %s): %s\n".formatted(
                    item.code(), item.title(), item.priority().getLabel().toLowerCase(), movement(item)));
            for (ProgressUpdateResponse update : item.updates()) {
                if (written >= MAX_UPDATES_IN_PROMPT) {
                    omitted++;
                    continue;
                }
                written++;
                text.append("   - %s, %s, queda en %d%%: %s%s\n".formatted(
                        format(update.createdAt()),
                        update.author().name(),
                        update.percent(),
                        shorten(update.description()),
                        update.evidences().isEmpty() ? "" : " [" + count(update.evidences().size(), "evidencia", "evidencias") + "]"));
            }
        }
        if (omitted > 0) {
            text.append("(y %s más que no se detallan aquí)\n".formatted(count(omitted, "avance", "avances")));
        }

        text.append("\nREQUERIMIENTOS CERRADOS EN EL PERIODO:\n");
        if (facts.closed().isEmpty()) {
            text.append("(ninguno)\n");
        }
        for (ClosedRequirement item : facts.closed()) {
            text.append("* %s \"%s\", cerrado con %d%% de avance%s\n".formatted(
                    item.code(), item.title(), item.progress(),
                    item.closureNote() == null ? "" : ". Nota de cierre: " + shorten(item.closureNote())));
        }

        text.append("\nREQUERIMIENTOS NUEVOS EN EL PERIODO:\n");
        if (facts.created().isEmpty()) {
            text.append("(ninguno)\n");
        }
        for (NewRequirement item : facts.created()) {
            text.append("* %s \"%s\" (prioridad %s), pedido por %s\n".formatted(
                    item.code(), item.title(), item.priority().getLabel().toLowerCase(), item.createdBy().name()));
        }

        text.append("\nRIESGOS ABIERTOS AL TERMINAR EL PERIODO:\n");
        if (facts.openRisks().isEmpty()) {
            text.append("(ninguno)\n");
        }
        for (OpenRisk risk : facts.openRisks()) {
            text.append("* %s \"%s\", nivel %s: %s%s\n".formatted(
                    risk.code(), risk.title(), risk.level().getLabel().toLowerCase(), withoutFinalPeriod(shorten(risk.description())),
                    risk.mitigation() == null ? "" : ". Plan: " + shorten(risk.mitigation())));
        }
        text.append("\nRIESGOS MITIGADOS EN EL PERIODO: ").append(facts.stats().mitigatedRisks()).append("\n");
        return text.toString();
    }

    private static String movement(RequirementProgress item) {
        return item.percentBefore() == item.percentAfter()
                ? "se mantiene en %d%%".formatted(item.percentAfter())
                : "pasó de %d%% a %d%%".formatted(item.percentBefore(), item.percentAfter());
    }

    private static String count(long amount, String singular, String plural) {
        return amount + " " + (amount == 1 ? singular : plural);
    }

    private static String shorten(String value) {
        String oneLine = value.replaceAll("\\s+", " ").trim();
        return oneLine.length() > MAX_UPDATE_CHARS ? oneLine.substring(0, MAX_UPDATE_CHARS) + "…" : oneLine;
    }

    /** Para poder encadenar otra frase detrás sin que queden dos puntos seguidos. */
    private static String withoutFinalPeriod(String value) {
        return value.endsWith(".") ? value.substring(0, value.length() - 1) : value;
    }

    private String format(Instant instant) {
        return dateTime.format(instant);
    }
}

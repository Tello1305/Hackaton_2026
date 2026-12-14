package com.uai.hackaton_base.modules.requirements.application.dto;

import com.uai.hackaton_base.modules.requirements.domain.Priority;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Indicadores del tablero, calculados con lo que la persona puede ver: la gerencia y el equipo técnico, todos los
 * requerimientos; un cliente, solo los suyos. Cada pantalla del tablero elige qué mostrar de aquí.
 */
public record DashboardResponse(
        long total,
        long pending,
        long inProgress,
        /** Cerrados por el equipo que todavía esperan la conformidad del cliente. */
        long awaitingApproval,
        /** Cerrados y con la conformidad del cliente. */
        long approved,
        /** Promedio del porcentaje de avance de los que no están cerrados. */
        int averageProgressOfOpen,
        long openRisks,
        long highRisks,
        /** Abiertos que llevan varios días sin actividad. */
        long stale,
        int staleAfterDays,
        /** Abiertos que el cliente devolvió y el equipo todavía no ha vuelto a cerrar. */
        long returned,
        /** Días que pasan, en promedio, desde que se registra un requerimiento hasta que el equipo lo cierra. Vacío si no hay cerrados. */
        Double averageDaysToClose,
        /** Días que tarda el cliente, en promedio, en dar su conformidad después del cierre. Vacío si no hay conformidades. */
        Double averageDaysToApprove,
        /** De cada 100 respuestas del cliente, cuántas fueron devoluciones. Vacío si el cliente aún no ha respondido nada. */
        Integer returnRate,
        /**
         * Minutos que pasan, en promedio, desde que el equipo registra un avance hasta que el cliente lo ve en el sistema.
         * Es el tiempo que antes se medía en días. Vacío si el cliente todavía no ha visto ninguno.
         */
        Double averageMinutesToClientView,
        /** Cuántos avances del periodo ya vio el cliente (con cuántos se calcula el promedio anterior). */
        long updatesSeenByClient,
        /** De cada 100 avances del periodo, cuántos llevan al menos una foto o un video. Vacío si no hay avances. */
        Integer evidenceCoverage,
        long updatesLast7Days,
        long updatesPrevious7Days,
        /** Avances registrados cada día, de más antiguo a más reciente. El último elemento es hoy. */
        List<DayActivity> activity,
        /** Trabajo de cada persona del equipo en el periodo, por orden alfabético. Vacío para los clientes. */
        List<PersonLoad> team,
        /** Lo que necesita atención, de más a menos urgente. Un requerimiento aparece una sola vez, por su motivo más urgente. */
        List<AttentionItem> attention
) {

    public record DayActivity(LocalDate date, long updates) {
    }

    public record PersonLoad(String name, long updates, long requirements) {
    }

    public enum AttentionType {
        /** El cliente lo devolvió y el equipo debe corregirlo. */
        RETURNED,
        /** Tiene un riesgo alto sin resolver. */
        HIGH_RISK,
        /** El equipo lo cerró y falta la conformidad del cliente. */
        AWAITING_APPROVAL,
        /** Lleva varios días sin actividad. */
        STALE,
        /** Registrado y todavía sin ningún avance. */
        NOT_STARTED
    }

    /**
     * @param detail lo que explica el motivo: el texto de la devolución o del riesgo; vacío en los demás casos
     * @param since  desde cuándo está así
     */
    public record AttentionItem(AttentionType type, Long requirementId, String code, String title, Priority priority,
                                int progress, String detail, Instant since) {
    }
}

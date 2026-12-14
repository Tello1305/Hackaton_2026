package com.uai.hackaton_base.shared.time;

import com.uai.hackaton_base.shared.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Convierte las fechas que elige la persona ("del 1 al 14 de diciembre") en un rango exacto.
 * Un día empieza y termina según la zona horaria del negocio (app.timezone), no la del servidor.
 */
@Component
public class DateRanges {

    private static final Instant BEGINNING = Instant.parse("1970-01-01T00:00:00Z");
    private static final Instant FOREVER = Instant.parse("9999-01-01T00:00:00Z");

    private final ZoneId zone;

    public DateRanges(@Value("${app.timezone:America/Lima}") String timezone) {
        this.zone = ZoneId.of(timezone);
    }

    public ZoneId zone() {
        return zone;
    }

    /** Cualquiera de las dos fechas puede faltar: "desde" sin "hasta" es de ese día en adelante. */
    public DateRange of(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("La fecha inicial no puede ser posterior a la fecha final");
        }
        Instant start = from != null ? from.atStartOfDay(zone).toInstant() : BEGINNING;
        Instant end = to != null ? to.plusDays(1).atStartOfDay(zone).toInstant() : FOREVER;
        return new DateRange(start, end, from != null || to != null);
    }
}

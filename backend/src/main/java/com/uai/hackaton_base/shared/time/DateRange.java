package com.uai.hackaton_base.shared.time;

import java.time.Instant;

/**
 * Un rango de fechas ya convertido a instantes: desde "start" (incluido) hasta "end" (sin incluir).
 * Se crea con DateRanges.of(desde, hasta). "bounded" es false cuando no se pidió ninguna fecha.
 */
public record DateRange(Instant start, Instant end, boolean bounded) {
}

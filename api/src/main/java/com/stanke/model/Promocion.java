package com.stanke.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Promoción con los videojuegos a los que aplica.
 * POST /promociones llama a pr_crear_promocion (RF-14); PUT solo cambia los
 * datos de la promoción (los CHECK de RN-10 responden 409).
 */
public record Promocion(
        Long id,
        String nombre,
        BigDecimal descuento,
        OffsetDateTime fechaInicio,
        OffsetDateTime fechaFin,
        List<Long> videojuegoIds) { }

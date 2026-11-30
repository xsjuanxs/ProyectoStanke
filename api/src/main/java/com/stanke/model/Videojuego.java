package com.stanke.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Fila de "videojuego". Es también el cuerpo de PUT /videojuegos/{id}:
 * allí se puede cambiar el precio (dispara trg_rn16_historial_precio) y el
 * estado pendiente → publicado → retirado (RF-13, lo hace el administrador).
 */
public record Videojuego(
        Long id,
        Long desarrolladorId,
        String titulo,
        String descripcion,
        BigDecimal precio,
        LocalDate fechaLanzamiento,
        String estado) { }

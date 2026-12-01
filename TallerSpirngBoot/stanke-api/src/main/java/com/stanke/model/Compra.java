package com.stanke.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Una fila de la tabla "compra".
 *
 *   id            BIGINT IDENTITY PRIMARY KEY
 *   usuario_id    BIGINT NOT NULL → usuario(id)
 *   videojuego_id BIGINT NOT NULL → videojuego(id)
 *   fecha         TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
 *   monto         NUMERIC(12,2) NOT NULL, >= 0
 *   estado        VARCHAR(20) NOT NULL: completada | reembolsada
 *
 * TIMESTAMPTZ se lee como OffsetDateTime (fecha + hora + zona).
 */
public class Compra {

    private long           id;
    private long           usuarioId;            // columna usuario_id
    private long           videojuegoId;         // columna videojuego_id
    private OffsetDateTime fecha;                 // la pone PostgreSQL (DEFAULT)
    private BigDecimal     monto;
    private String         estado = "completada"; // mismo DEFAULT que la tabla

    public Compra() { }

    public long getId()                              { return id; }
    public void setId(long id)                       { this.id = id; }

    public long getUsuarioId()                       { return usuarioId; }
    public void setUsuarioId(long usuarioId)         { this.usuarioId = usuarioId; }

    public long getVideojuegoId()                    { return videojuegoId; }
    public void setVideojuegoId(long videojuegoId)   { this.videojuegoId = videojuegoId; }

    public OffsetDateTime getFecha()                 { return fecha; }
    public void setFecha(OffsetDateTime fecha)       { this.fecha = fecha; }

    public BigDecimal getMonto()                     { return monto; }
    public void setMonto(BigDecimal monto)           { this.monto = monto; }

    public String getEstado()                        { return estado; }
    public void setEstado(String estado)             { this.estado = estado; }
}

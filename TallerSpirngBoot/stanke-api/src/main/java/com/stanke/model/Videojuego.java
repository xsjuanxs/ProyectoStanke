package com.stanke.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Una fila de la tabla "videojuego".
 *
 *   id                BIGINT IDENTITY PRIMARY KEY
 *   titulo            VARCHAR(200) NOT NULL, UNIQUE
 *   descripcion       TEXT                 (puede ser NULL)
 *   precio            NUMERIC(12,2) NOT NULL, >= 0
 *   fecha_lanzamiento DATE                 (puede ser NULL)
 *   estado            VARCHAR(20) NOT NULL: pendiente | publicado | retirado
 *
 * id en long porque la columna es BIGINT. Precio en BigDecimal (NUMERIC es exacto).
 */
public class Videojuego {

    private long       id;
    private String     titulo;
    private String     descripcion;
    private BigDecimal precio;
    private LocalDate  fechaLanzamiento;      // columna fecha_lanzamiento
    private String     estado = "pendiente";  // mismo DEFAULT que la tabla (RN-07)

    public Videojuego() { }

    public long getId()                                   { return id; }
    public void setId(long id)                            { this.id = id; }

    public String getTitulo()                             { return titulo; }
    public void setTitulo(String titulo)                  { this.titulo = titulo; }

    public String getDescripcion()                        { return descripcion; }
    public void setDescripcion(String descripcion)        { this.descripcion = descripcion; }

    public BigDecimal getPrecio()                         { return precio; }
    public void setPrecio(BigDecimal precio)              { this.precio = precio; }

    public LocalDate getFechaLanzamiento()                { return fechaLanzamiento; }
    public void setFechaLanzamiento(LocalDate f)          { this.fechaLanzamiento = f; }

    public String getEstado()                             { return estado; }
    public void setEstado(String estado)                  { this.estado = estado; }
}

package com.stanke.model;

/** Fila de "desarrollador" (perfil 1:1 de un usuario con rol desarrollador). */
public record Desarrollador(
        Long id,
        Long usuarioId,
        String nombre,
        String pais,
        String sitioWeb) { }

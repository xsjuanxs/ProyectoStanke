package com.stanke.model;

/**
 * Cuerpo JSON de POST /usuarios y PUT /usuarios/{id}.
 * La contraseña llega en claro y se guarda como hash BCrypt (RNF-01).
 * En el PUT la contraseña es opcional: si viene vacía no se cambia.
 */
public record UsuarioRequest(
        String nombre,
        String correo,
        String contrasena,
        String rol,
        String estado) { }

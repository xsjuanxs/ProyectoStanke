package com.stanke.model;

/** Cuerpo JSON de POST /auth/login. La contraseña llega en claro y se compara con el hash BCrypt. */
public record LoginRequest(
        String correo,
        String contrasena) { }

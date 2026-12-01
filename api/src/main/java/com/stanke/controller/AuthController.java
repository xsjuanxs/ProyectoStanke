package com.stanke.controller;

import com.stanke.model.LoginRequest;
import com.stanke.model.Usuario;
import com.stanke.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Inicio de sesión.
 *
 *   POST /auth/login {correo, contrasena}   200 · 400 · 401 · 403
 *
 * Compara la contraseña con contrasena_hash usando BCrypt (RNF-01) y devuelve
 * los datos del usuario y su rol; con el rol la interfaz decide qué pestañas
 * muestra (jugador, desarrollador o administrador). Si el usuario es
 * desarrollador también devuelve el id de su perfil en "desarrolladorId".
 *
 * No genera token: la sesión la guarda la interfaz (sessionStorage).
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UsuarioRepository repo;

    public AuthController(UsuarioRepository repo) {
        this.repo = repo;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody LoginRequest datos) {
        if (datos.correo() == null || datos.correo().isBlank()
                || datos.contrasena() == null || datos.contrasena().isBlank()) {
            throw new IllegalArgumentException("El correo y la contraseña son obligatorios");    // 400
        }

        Optional<Usuario> encontrado = repo.autenticar(datos.correo().trim(), datos.contrasena());
        if (encontrado.isEmpty()) {
            // El mismo mensaje si el correo no existe o la contraseña no coincide:
            // así no se revela qué correos están registrados.
            return error(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos");             // 401
        }

        Usuario u = encontrado.get();
        if (!"activo".equals(u.estado())) {
            return error(HttpStatus.FORBIDDEN, "La cuenta de " + u.correo() + " está suspendida"); // 403
        }

        Map<String, Object> sesion = new HashMap<>();
        sesion.put("id", u.id());
        sesion.put("nombre", u.nombre());
        sesion.put("correo", u.correo());
        sesion.put("rol", u.rol());
        sesion.put("saldo", u.saldo());
        sesion.put("desarrolladorId", "desarrollador".equals(u.rol())
                ? repo.desarrolladorDe(u.id()).orElse(null) : null);
        return ResponseEntity.ok(sesion);
    }

    private static ResponseEntity<Map<String, Object>> error(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).body(Map.of("error", mensaje));
    }
}

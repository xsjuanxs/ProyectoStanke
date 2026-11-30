package com.stanke.error;

import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Map;

/**
 * Traduce los errores a respuestas HTTP con cuerpo {"error": "mensaje"}.
 * La interfaz muestra ese mensaje tal cual al usuario.
 *
 *   404  NoEncontradoException               el id no existe
 *   400  RAISE EXCEPTION (SQLSTATE P0001)     regla de negocio de un procedimiento
 *   400  JSON mal formado / parámetro inválido / IllegalArgumentException
 *   409  SQLSTATE 23xxx                       FK, CHECK, UNIQUE, NOT NULL y los
 *                                             triggers que usan esos códigos
 *   500  cualquier otro error (detalle en la consola)
 */
@RestControllerAdvice
public class ManejadorErrores {

    @ExceptionHandler(NoEncontradoException.class)
    public ResponseEntity<Map<String, String>> noEncontrado(NoEncontradoException e) {
        return respuesta(HttpStatus.NOT_FOUND, e.getMessage());
    }

    /** Violó una restricción (o un trigger con ERRCODE 23xxx) → 409 Conflict. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> integridad(DataIntegrityViolationException e) {
        return respuesta(HttpStatus.CONFLICT, mensajeDePostgres(e));
    }

    /** RAISE EXCEPTION de un procedimiento (P0001) → 400; otro error de BD → 500. */
    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Map<String, String>> baseDeDatos(DataAccessException e) {
        if (e.getMostSpecificCause() instanceof PSQLException pg) {
            String estado = pg.getSQLState();
            if ("P0001".equals(estado)) {
                return respuesta(HttpStatus.BAD_REQUEST, mensajeDePostgres(e));
            }
            if (estado != null && estado.startsWith("23")) {          // por si no vino traducida
                return respuesta(HttpStatus.CONFLICT, mensajeDePostgres(e));
            }
        }
        e.printStackTrace();
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR,
                "Error de base de datos: " + mensajeDePostgres(e));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> jsonInvalido(HttpMessageNotReadableException e) {
        return respuesta(HttpStatus.BAD_REQUEST,
                "El cuerpo JSON no es válido o tiene un tipo de dato incorrecto");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> parametroInvalido(MethodArgumentTypeMismatchException e) {
        return respuesta(HttpStatus.BAD_REQUEST,
                "El parámetro '" + e.getName() + "' tiene un valor inválido: " + e.getValue());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> argumentoInvalido(IllegalArgumentException e) {
        return respuesta(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    private static ResponseEntity<Map<String, String>> respuesta(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).body(Map.of("error", mensaje));
    }

    /**
     * Mensaje de PostgreSQL sin el prefijo "ERROR:". Si el servidor envía un
     * detalle (p. ej. "La llave (id)=(7) todavía es referida desde la tabla compra")
     * se agrega, porque explica al usuario por qué se rechazó la operación.
     */
    private static String mensajeDePostgres(DataAccessException e) {
        Throwable causa = e.getMostSpecificCause();
        if (causa instanceof PSQLException pg && pg.getServerErrorMessage() != null) {
            ServerErrorMessage m = pg.getServerErrorMessage();
            String texto = m.getMessage();
            if (m.getDetail() != null && !m.getDetail().isBlank()) {
                texto += ". " + m.getDetail();
            }
            return texto;
        }
        String m = causa.getMessage() == null ? causa.toString() : causa.getMessage();
        return m.split("\n")[0].replace("ERROR: ", "");
    }
}

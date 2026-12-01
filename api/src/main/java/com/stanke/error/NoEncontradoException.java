package com.stanke.error;

/** El recurso pedido (por id) no existe → el ManejadorErrores responde 404. */
public class NoEncontradoException extends RuntimeException {

    public NoEncontradoException(String mensaje) {
        super(mensaje);
    }

    /** Ej.: NoEncontradoException.de("El videojuego", 99) → "El videojuego 99 no existe". */
    public static NoEncontradoException de(String recurso, Object id) {
        return new NoEncontradoException(recurso + " " + id + " no existe");
    }
}

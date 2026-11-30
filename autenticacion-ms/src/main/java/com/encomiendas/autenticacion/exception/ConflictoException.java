package com.encomiendas.autenticacion.exception;

/**
 * La solicitud es válida, pero choca con el estado actual de los datos
 * (registro duplicado, transición de estado no permitida, recurso en uso). Responde 409.
 */
public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}

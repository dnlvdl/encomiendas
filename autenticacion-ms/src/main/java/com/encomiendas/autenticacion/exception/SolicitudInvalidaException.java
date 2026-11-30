package com.encomiendas.autenticacion.exception;

/**
 * Los datos recibidos no cumplen una regla de negocio. Responde 400.
 */
public class SolicitudInvalidaException extends RuntimeException {

    public SolicitudInvalidaException(String mensaje) {
        super(mensaje);
    }
}

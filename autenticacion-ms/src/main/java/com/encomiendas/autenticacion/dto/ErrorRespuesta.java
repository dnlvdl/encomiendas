package com.encomiendas.autenticacion.dto;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;

/**
 * Formato único de error para todas las respuestas fallidas del microservicio.
 */
public record ErrorRespuesta(
        LocalDateTime timestamp,
        int status,
        String error,
        String mensaje,
        String ruta,
        List<String> detalles) {

    public static ErrorRespuesta de(HttpStatus status, String mensaje, String ruta, List<String> detalles) {
        return new ErrorRespuesta(LocalDateTime.now(), status.value(), status.getReasonPhrase(),
                mensaje, ruta, detalles);
    }
}

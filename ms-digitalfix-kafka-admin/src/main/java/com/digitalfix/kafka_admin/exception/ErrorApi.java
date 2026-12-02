package com.digitalfix.kafka_admin.exception;

import java.time.LocalDateTime;

/**
 * Estructura estándar de respuesta para errores de la API REST.
 */
public record ErrorApi(
        LocalDateTime timestamp,
        int status,
        String error,
        String mensaje,
        String ruta
) {
}

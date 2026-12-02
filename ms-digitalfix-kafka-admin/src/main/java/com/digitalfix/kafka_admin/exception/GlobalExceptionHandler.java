package com.digitalfix.kafka_admin.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.errors.TopicExistsException;
import org.apache.kafka.common.errors.UnknownTopicOrPartitionException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

/**
 * Manejador global de excepciones para traducir fallos de Kafka y validación a respuestas HTTP.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Procesa errores asíncronos devueltos por {@link org.apache.kafka.clients.admin.AdminClient}.
     */
    @ExceptionHandler(ExecutionException.class)
    public ResponseEntity<ErrorApi> manejarExecutionException(ExecutionException ex, HttpServletRequest request) {
        Throwable causa = ex.getCause();
        HttpStatus estado = resolverEstadoKafka(causa);
        String mensaje = (causa != null && causa.getMessage() != null) ? causa.getMessage() : ex.getMessage();

        log.error("Error de ejecución en Kafka [{}]: {}", estado.value(), mensaje, ex);
        return construirRespuesta(estado, mensaje, request);
    }

    /**
     * Procesa errores de validación Jakarta Bean Validation en cuerpos de petición.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorApi> manejarValidacion(MethodArgumentNotValidException ex, HttpServletRequest request) {
        String detalleCampos = ex.getBindingResult().getFieldErrors().stream()
                .map(this::formatearErrorCampo)
                .collect(Collectors.joining("; "));

        log.warn("Validación fallida en {}: {}", request.getRequestURI(), detalleCampos);
        return construirRespuesta(HttpStatus.BAD_REQUEST, detalleCampos, request);
    }

    /**
     * Captura cualquier excepción no controlada para devolver un error HTTP 500 consistente.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorApi> manejarExcepcionGeneral(Exception ex, HttpServletRequest request) {
        log.error("Error inesperado en {}", request.getRequestURI(), ex);
        String mensaje = ex.getMessage() != null ? ex.getMessage() : "Error interno del servidor";
        return construirRespuesta(HttpStatus.INTERNAL_SERVER_ERROR, mensaje, request);
    }

    private HttpStatus resolverEstadoKafka(Throwable causa) {
        if (causa instanceof TopicExistsException) {
            return HttpStatus.CONFLICT;
        }
        if (causa instanceof UnknownTopicOrPartitionException) {
            return HttpStatus.NOT_FOUND;
        }
        return HttpStatus.INTERNAL_SERVER_ERROR;
    }

    private String formatearErrorCampo(FieldError fieldError) {
        return fieldError.getField() + ": " + fieldError.getDefaultMessage();
    }

    private ResponseEntity<ErrorApi> construirRespuesta(HttpStatus estado, String mensaje, HttpServletRequest request) {
        ErrorApi error = new ErrorApi(
                LocalDateTime.now(),
                estado.value(),
                estado.getReasonPhrase(),
                mensaje,
                request.getRequestURI()
        );
        return ResponseEntity.status(estado).body(error);
    }
}

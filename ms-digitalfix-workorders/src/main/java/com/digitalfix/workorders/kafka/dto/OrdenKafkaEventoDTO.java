package com.digitalfix.workorders.kafka.dto;

import com.digitalfix.workorders.dto.OrdenTrabajoDTO;
import com.digitalfix.workorders.model.EstadoOrden;

import java.time.LocalDateTime;

/**
 * Evento de dominio publicado hacia Apache Kafka para Auditoria y Reporteria.
 *
 * Incluye:
 *  - eventId (UUID): garantiza idempotencia en los consumidores.
 *  - tipoEvento: identifica la accion ocurrida ("ORDEN_CREADA", "ESTADO_ACTUALIZADO").
 *  - estadoAnterior / estadoNuevo: trazabilidad de transiciones de estado.
 *  - actor / origen: auditoria de quien y que servicio origino el evento.
 *  - orden: snapshot completo de la orden al momento del evento.
 */
public record OrdenKafkaEventoDTO(
        String eventId,
        String tipoEvento,
        LocalDateTime timestamp,
        Long ordenId,
        EstadoOrden estadoAnterior,
        EstadoOrden estadoNuevo,
        String actor,
        String origen,
        OrdenTrabajoDTO orden
) {
}

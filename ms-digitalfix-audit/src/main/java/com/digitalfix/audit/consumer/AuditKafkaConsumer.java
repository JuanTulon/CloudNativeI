package com.digitalfix.audit.consumer;

import com.digitalfix.audit.model.AuditEvent;
import com.digitalfix.audit.repository.AuditEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuditKafkaConsumer {
    private final AuditEventRepository repository;

    @KafkaListener(
            topics = "${app.kafka.topic.workorders-events:workorders.events}",
            groupId = "${spring.kafka.consumer.group-id}")
    public void consumir(Map<String, Object> payload) {
        String eventId = value(payload.get("eventId"));
        if (eventId == null) {
            throw new IllegalArgumentException("El evento Kafka no contiene eventId");
        }
        String tipoEvento = value(payload.get("tipoEvento"));
        String estadoAnterior = value(payload.get("estadoAnterior"));
        String estadoNuevo = value(payload.get("estadoNuevo"));
        String detalles = value(payload.get("detalles"));
        if (detalles == null && estadoNuevo != null) {
            detalles = estadoAnterior == null ? estadoNuevo : estadoAnterior + " -> " + estadoNuevo;
        }
        AuditEvent event = repository.findByEventId(eventId).orElseGet(AuditEvent::new);
        event.setEventId(eventId);
        event.setTipoEvento(tipoEvento);
        event.setTimestamp(timestamp(payload.get("timestamp")));
        event.setOrdenId(longValue(payload.get("ordenId")));
        event.setEstadoAnterior(estadoAnterior);
        event.setEstadoNuevo(estadoNuevo);
        event.setActor(value(payload.get("actor")));
        event.setOrigen(value(payload.get("origen")));
        event.setRecursoTipo(value(payload.get("recursoTipo")));
        event.setRecursoId(value(payload.get("recursoId")));
        event.setDetalles(detalles);
        repository.save(event);
    }

    @KafkaListener(
            topics = "${app.kafka.topic.audit-dlt:workorders.events.audit.DLT}",
            groupId = "${spring.kafka.consumer.group-id}-dlt")
    public void consumirDlt(Map<String, Object> payload) {
        log.error("[AUDIT-DLT] Evento fallido enviado a auditoría muerta: {}", payload);
    }

    private LocalDateTime timestamp(Object value) {
        if (value == null) {
            return LocalDateTime.now();
        }
        if (value instanceof List<?> components) {
            if (components.size() < 6 || components.size() > 7) {
                throw new IllegalArgumentException("El timestamp Kafka tiene un formato no válido");
            }
            return LocalDateTime.of(
                    integerValue(components.get(0)),
                    integerValue(components.get(1)),
                    integerValue(components.get(2)),
                    integerValue(components.get(3)),
                    integerValue(components.get(4)),
                    integerValue(components.get(5)),
                    components.size() == 7 ? integerValue(components.get(6)) : 0);
        }
        return LocalDateTime.parse(String.valueOf(value));
    }

    private int integerValue(Object value) {
        return value instanceof Number number ? number.intValue() : Integer.parseInt(String.valueOf(value));
    }

    private Long longValue(Object value) {
        if (value == null) {
            return null;
        }
        return value instanceof Number number ? number.longValue() : Long.valueOf(String.valueOf(value));
    }

    private String value(Object value) {
        return value == null || "null".equals(value) ? null : String.valueOf(value);
    }
}

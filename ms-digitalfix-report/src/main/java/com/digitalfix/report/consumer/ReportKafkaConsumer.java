package com.digitalfix.report.consumer;

import com.digitalfix.report.model.ReportMetric;
import com.digitalfix.report.repository.ReportMetricRepository;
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
public class ReportKafkaConsumer {
    private final ReportMetricRepository repository;

    @KafkaListener(
            topics = "${app.kafka.topic.workorders-events:workorders.events}",
            groupId = "${spring.kafka.consumer.group-id}")
    public void consumir(Map<String, Object> payload) {
        String eventId = value(payload.get("eventId"));
        if (eventId == null) {
            throw new IllegalArgumentException("El evento Kafka no contiene eventId");
        }
        Map<?, ?> orden = payload.get("orden") instanceof Map<?, ?> map ? map : Map.of();
        ReportMetric metric = repository.findByEventId(eventId).orElseGet(ReportMetric::new);
        metric.setEventId(eventId);
        metric.setOrdenId(longValue(payload.get("ordenId")));
        metric.setServiceId(integerValue(orden.get("servicioId")));
        metric.setTipoEvento(value(payload.get("tipoEvento")));
        metric.setEstadoNuevo(value(payload.get("estadoNuevo")));
        metric.setTimestamp(timestamp(payload.get("timestamp")));
        repository.save(metric);
    }

    @KafkaListener(
            topics = "${app.kafka.topic.report-dlt:workorders.events.report.DLT}",
            groupId = "${spring.kafka.consumer.group-id}-dlt")
    public void consumirDlt(Map<String, Object> payload) {
        log.error("[REPORT-DLT] Evento fallido enviado a report DLT: {}", payload);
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

    private Long longValue(Object value) {
        if (value == null) {
            return null;
        }
        return value instanceof Number number ? number.longValue() : Long.valueOf(String.valueOf(value));
    }

    private Integer integerValue(Object value) {
        if (value == null) {
            return null;
        }
        return value instanceof Number number ? number.intValue() : Integer.valueOf(String.valueOf(value));
    }

    private String value(Object value) {
        return value == null || "null".equals(value) ? null : String.valueOf(value);
    }
}

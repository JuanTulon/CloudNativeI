package com.digitalfix.catalogo.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class CatalogoKafkaProducer {

    private static final String ORIGEN = "ms-digitalfix-catalog";

    private final KafkaTemplate<String, Map<String, Object>> kafkaTemplate;

    @Value("${app.kafka.topic.workorders-events}")
    private String topic;

    public void publicar(
            String tipoEvento,
            String recursoTipo,
            Integer recursoId,
            Long ordenId,
            String detalles) {
        String eventId = UUID.randomUUID().toString();
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("eventId", eventId);
        event.put("tipoEvento", tipoEvento);
        event.put("timestamp", LocalDateTime.now().toString());
        event.put("ordenId", ordenId);
        event.put("estadoAnterior", null);
        event.put("estadoNuevo", null);
        event.put("actor", obtenerActorActual());
        event.put("origen", ORIGEN);
        event.put("recursoTipo", recursoTipo);
        event.put("recursoId", String.valueOf(recursoId));
        event.put("detalles", detalles);

        String key = ordenId == null ? recursoTipo + "-" + recursoId : "orden-" + ordenId;
        kafkaTemplate.send(topic, key, event).whenComplete((result, error) -> {
            if (error != null) {
                log.error("No se pudo publicar evento {} para {} {}", tipoEvento, recursoTipo, recursoId, error);
                return;
            }
            log.info("Evento Kafka publicado: tipo={}, recurso={}#{}, ordenId={}, eventId={}",
                    tipoEvento, recursoTipo, recursoId, ordenId, eventId);
        });
    }

    private String obtenerActorActual() {
        return resolverActor(SecurityContextHolder.getContext().getAuthentication());
    }

    static String resolverActor(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return "SISTEMA";
        }

        String actor;
        if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
            var jwt = jwtAuthentication.getToken();
            actor = firstNonBlank(
                    jwt.getClaimAsString("name"),
                    joinName(jwt.getClaimAsString("given_name"), jwt.getClaimAsString("family_name")),
                    jwt.getClaimAsString("email"),
                    jwt.getSubject(),
                    authentication.getName());
        } else {
            actor = firstNonBlank(authentication.getName());
        }
        return actor != null ? actor : "SISTEMA";
    }

    private static String joinName(String givenName, String familyName) {
        return firstNonBlank(
                (givenName == null ? "" : givenName.trim())
                        + (familyName == null || familyName.isBlank() ? "" : " " + familyName.trim()));
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }
}

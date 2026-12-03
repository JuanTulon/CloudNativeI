package com.digitalfix.workorders.kafka.producer;

import com.digitalfix.workorders.dto.OrdenTrabajoDTO;
import com.digitalfix.workorders.kafka.dto.OrdenKafkaEventoDTO;
import com.digitalfix.workorders.model.EstadoOrden;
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
import java.util.UUID;

/**
 * Productor de eventos de ordenes de trabajo hacia Apache Kafka.
 *
 * Publica eventos asincronos al topico configurado usando el ID de la orden
 * como clave de particion para garantizar orden cronologico por entidad.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrdenKafkaProducer {

    private static final String ORIGEN = "ms-digitalfix-workorders";
    private static final String EVENTO_ORDEN_CREADA = "ORDEN_CREADA";
    private static final String EVENTO_ESTADO_ACTUALIZADO = "ESTADO_ACTUALIZADO";

    private final KafkaTemplate<String, OrdenKafkaEventoDTO> kafkaTemplate;

    @Value("${app.kafka.topic.workorders-events}")
    private String topicoWorkordersEvents;

    /**
     * Publica un evento cuando se crea una nueva orden de trabajo.
     */
    public void publicarOrdenCreada(OrdenTrabajoDTO orden) {
        OrdenKafkaEventoDTO evento = construirEvento(EVENTO_ORDEN_CREADA, orden, null);
        enviarEvento(evento);
    }

    /**
     * Publica un evento cuando cambia el estado de una orden de trabajo existente.
     */
    public void publicarCambioEstado(OrdenTrabajoDTO orden, EstadoOrden estadoAnterior) {
        OrdenKafkaEventoDTO evento = construirEvento(EVENTO_ESTADO_ACTUALIZADO, orden, estadoAnterior);
        enviarEvento(evento);
    }

    private OrdenKafkaEventoDTO construirEvento(
            String tipoEvento,
            OrdenTrabajoDTO orden,
            EstadoOrden estadoAnterior) {
        Long ordenId = orden.getIdOrdenTrabajo() != null// Key del mensaje, Kafka
                // aplica un hash determinista (Murmur2) que garantiza que todos los eventos
                // de una misma orden caigan siempre en la misma partición, asegurando un orden
                // cronológico estricto
                ? orden.getIdOrdenTrabajo().longValue()
                : null;

        // Evento con identidad única (UUID) para diferenciación en el flujo de kafka
        return new OrdenKafkaEventoDTO(
                UUID.randomUUID().toString(),
                tipoEvento,
                LocalDateTime.now(),
                ordenId,
                estadoAnterior,
                orden.getEstado(),
                obtenerActorActual(),
                ORIGEN,
                orden);
    }

    // Obtiene el usuario actual desde el contexto de seguridad de Spring Security
    // Si no hay usuario autenticado (ej: consumidor automático), devuelve "SISTEMA"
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

    private void enviarEvento(OrdenKafkaEventoDTO evento) {
        String key = String.valueOf(evento.ordenId());

        // Envía el evento al topic configurado, usando el ID de la orden como clave
        // para garantizar orden por entidad
        kafkaTemplate.send(topicoWorkordersEvents, key, evento)
                .whenComplete((resultado, ex) -> {
                    if (ex != null) {
                        log.error(
                                "[KAFKA PRODUCER] Error al publicar evento | tipo={} | ordenId={} | eventId={} | motivo={}",
                                evento.tipoEvento(),
                                evento.ordenId(),
                                evento.eventId(),
                                ex.getMessage(),
                                ex);
                        return;
                    }

                    if (resultado != null && resultado.getRecordMetadata() != null) {
                        var metadata = resultado.getRecordMetadata();
                        log.info(
                                "[KAFKA PRODUCER] Evento publicado -> topic={} | partition={} | offset={} | tipo={} | ordenId={} | eventId={}",
                                metadata.topic(),
                                metadata.partition(),
                                metadata.offset(),
                                evento.tipoEvento(),
                                evento.ordenId(),
                                evento.eventId());
                    }
                });
    }
}

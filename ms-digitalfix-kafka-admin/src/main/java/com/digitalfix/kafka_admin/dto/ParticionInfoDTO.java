package com.digitalfix.kafka_admin.dto;

import java.util.List;

/**
 * Información detallada de una partición perteneciente a un tópico de Kafka.
 */
public record ParticionInfoDTO(
        int numeroParticion,
        String brokerLider,
        List<String> brokersReplicas,
        List<String> replicasSincronizadasIsr
) {
}

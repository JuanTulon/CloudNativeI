package com.digitalfix.kafka_admin.dto;

import java.util.List;

/**
 * Resumen del estado actual del clúster de Apache Kafka.
 */
public record ClusterInfoDTO(
        String clusterId,
        String brokerController,
        int totalBrokersActivos,
        List<String> nodos
) {
}

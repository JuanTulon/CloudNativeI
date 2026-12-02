package com.digitalfix.kafka_admin.dto;

/**
 * Información básica de un grupo de consumidores registrado en Kafka.
 */
public record ConsumerGroupInfoDTO(
        String groupId,
        String estado
) {
}

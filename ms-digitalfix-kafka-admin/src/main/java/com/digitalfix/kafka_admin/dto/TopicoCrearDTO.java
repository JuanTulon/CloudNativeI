package com.digitalfix.kafka_admin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * DTO de entrada para solicitar la creación de un tópico en Apache Kafka.
 */
public record TopicoCrearDTO(
        @NotBlank(message = "El nombre del tópico es obligatorio")
        String nombre,

        @Min(value = 1, message = "El número de particiones debe ser al menos 1")
        @Max(value = 12, message = "El número de particiones no puede superar 12")
        int particiones,

        @Min(value = 1, message = "El factor de replicación debe ser al menos 1")
        @Max(value = 3, message = "El factor de replicación no puede superar 3")
        short factorReplicacion,

        @NotBlank(message = "La política de limpieza es obligatoria")
        String politicaLimpieza,

        @Min(value = 60000, message = "La retención mínima debe ser de 60000 ms")
        long retencionMs
) {
}

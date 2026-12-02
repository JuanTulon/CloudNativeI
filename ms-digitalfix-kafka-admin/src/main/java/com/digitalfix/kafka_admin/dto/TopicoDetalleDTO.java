package com.digitalfix.kafka_admin.dto;

import java.util.List;
import java.util.Map;

/**
 * Representación detallada de un tópico de Kafka, sus particiones y configuraciones clave.
 */
public record TopicoDetalleDTO(
        String nombre,
        int totalParticiones,
        List<ParticionInfoDTO> particiones,
        Map<String, String> configuraciones
) {
}

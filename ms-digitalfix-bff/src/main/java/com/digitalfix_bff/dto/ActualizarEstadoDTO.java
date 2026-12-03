package com.digitalfix_bff.dto;

public record ActualizarEstadoDTO(
        EstadoOrden estado,
        String status,
        String tecnicoAsignadoId,
        Integer repuestoCantidad,
        String observaciones
) {
}

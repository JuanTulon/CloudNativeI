package com.digitalfix_bff.controller;

// Controller que expone los métodos que se van a comunicar con el microservicio de ordenes de trabajo
// Usa el feignClient para comunicarse con el microservicio de ordenes de trabajo
import com.digitalfix_bff.client.OrdenTrabajoClient;
import com.digitalfix_bff.dto.ActualizarEstadoDTO;
import com.digitalfix_bff.dto.OrdenTrabajoCrearDTO;
import com.digitalfix_bff.dto.OrdenTrabajoDTO;
import com.digitalfix_bff.dto.EstadoOrden;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDateTime;

@RestController
// Path base para el BFF de ordenes de trabajo
@RequestMapping({ "/api/bff/workorders", "/api/workorders" })
@RequiredArgsConstructor
public class BffOrdenTrabajoController {

    private final OrdenTrabajoClient ordenTrabajoClient;

    @PostMapping
    @PreAuthorize("hasAnyRole('Cliente', 'Admin', 'Supervisor')")
    public OrdenTrabajoDTO crearOrden(@RequestBody OrdenTrabajoCrearDTO dto) {
        return ordenTrabajoClient.crearOrden(dto);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('Cliente', 'Supervisor', 'Admin', 'Auditor')")
    public OrdenTrabajoDTO obtenerOrdenPorId(@PathVariable("id") Long id) {
        return ordenTrabajoClient.obtenerOrdenPorId(id);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('Supervisor', 'Admin', 'Auditor', 'Cliente')")
    public java.util.List<OrdenTrabajoDTO> obtenerTodas(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return ordenTrabajoClient.obtenerTodas(status, from, to);
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('Supervisor', 'Admin')")
    public OrdenTrabajoDTO actualizarEstado(@PathVariable("id") Long id, @RequestBody ActualizarEstadoDTO dto) {
        EstadoOrden estado = dto.estado();
        if (estado == null && dto.status() != null) {
            estado = EstadoOrden.valueOf(dto.status());
        }
        return ordenTrabajoClient.actualizarEstado(id,
                new ActualizarEstadoDTO(
                        estado,
                        estado == null ? null : estado.name(),
                        dto.tecnicoAsignadoId(),
                        dto.repuestoCantidad(),
                        dto.observaciones()));
    }
}

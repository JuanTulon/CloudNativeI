package com.digitalfix_bff.client;

import com.digitalfix_bff.config.FeignClientConfig;
import com.digitalfix_bff.dto.ActualizarEstadoDTO;
import com.digitalfix_bff.dto.OrdenTrabajoCrearDTO;
import com.digitalfix_bff.dto.OrdenTrabajoDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDateTime;

// Interface que define los métodos que se van a comunicar con el microservicio de ordenes de trabajo
//url del servicio de ordenes de trabajo: http://localhost:8081/api/workorders
@FeignClient(name = "ordenes-trabajo", url = "${WORKORDERS_URL:http://localhost:8081/api/workorders}", configuration = FeignClientConfig.class)
public interface OrdenTrabajoClient {

    @PostMapping
    OrdenTrabajoDTO crearOrden(@RequestBody OrdenTrabajoCrearDTO dto);

    @GetMapping("/{id}")
    OrdenTrabajoDTO obtenerOrdenPorId(@PathVariable("id") Long id);

    @GetMapping
    java.util.List<OrdenTrabajoDTO> obtenerTodas(
            @RequestParam(value="status", required=false) String status,
            @RequestParam(value="from", required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(value="to", required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime to);

    @PutMapping("/{id}/status")
    OrdenTrabajoDTO actualizarEstado(@PathVariable("id") Long id, @RequestBody ActualizarEstadoDTO dto);
}

package com.digitalfix.kafka_admin.controller;

import com.digitalfix.kafka_admin.dto.*;
import com.digitalfix.kafka_admin.service.KafkaAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/kafka-admin")
@RequiredArgsConstructor
@Tag(name = "Kafka Admin", description = "Administración de tópicos, particiones, réplicas y clúster Apache Kafka")
public class KafkaAdminController {

    private final KafkaAdminService kafkaAdminService;

    @GetMapping("/cluster")
    @Operation(summary = "Inspeccionar estado del clúster Kafka (brokers activos y nodo Controller)")
    public ResponseEntity<ClusterInfoDTO> obtenerInfoCluster() throws Exception {
        return ResponseEntity.ok(kafkaAdminService.obtenerInfoCluster());
    }

    @PostMapping("/topics/bootstrap")
    @Operation(summary = "Inicializar topología oficial de DigitalFix (workorders.events, audit.timeline y DLTs)")
    public ResponseEntity<Map<String, String>> inicializarTopologia() throws Exception {
        return ResponseEntity.status(HttpStatus.CREATED).body(kafkaAdminService.inicializarTopicosDigitalFix());
    }

    @PostMapping("/topics")
    @Operation(summary = "Crear un nuevo tópico personalizado en Kafka")
    public ResponseEntity<TopicoDetalleDTO> crearTopico(@Valid @RequestBody TopicoCrearDTO dto) throws Exception {
        return ResponseEntity.status(HttpStatus.CREATED).body(kafkaAdminService.crearTopico(dto));
    }

    @GetMapping("/topics")
    @Operation(summary = "Listar todos los tópicos creados en el clúster")
    public ResponseEntity<Set<String>> listarTopicos() throws Exception {
        return ResponseEntity.ok(kafkaAdminService.listarNombresTopicos());
    }

    @GetMapping("/topics/{nombre}")
    @Operation(summary = "Obtener detalle de particiones, líderes, réplicas ISR y políticas de un tópico")
    public ResponseEntity<TopicoDetalleDTO> obtenerDetalleTopico(@PathVariable String nombre) throws Exception {
        return ResponseEntity.ok(kafkaAdminService.obtenerDetalleTopico(nombre));
    }

    @DeleteMapping("/topics/{nombre}")
    @Operation(summary = "Eliminar un tópico del clúster")
    public ResponseEntity<Void> eliminarTopico(@PathVariable String nombre) throws Exception {
        kafkaAdminService.eliminarTopico(nombre);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/consumer-groups")
    @Operation(summary = "Listar los Consumer Groups activos y su estado")
    public ResponseEntity<List<ConsumerGroupInfoDTO>> listarConsumerGroups() throws Exception {
        return ResponseEntity.ok(kafkaAdminService.listarConsumerGroups());
    }
}
package com.digitalfix.kafka_admin.service;

import com.digitalfix.kafka_admin.dto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.*;
import org.apache.kafka.common.Node;
import org.apache.kafka.common.config.ConfigResource;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaAdminService {

        private final AdminClient adminClient;
        private static final long TIMEOUT_SEGUNDOS = 10L;

        /**
         * Inicializa toda la topología oficial exigida por el Caso 6 - DigitalFix:
         * 1. workorders.events (3 particiones, 3 réplicas, delete, 5 días)
         * 2. audit.timeline (3 particiones, 3 réplicas, compact,delete, 15 días)
         * 3. workorders.events.audit.DLT (3 particiones, 3 réplicas, delete, 7 días)
         * 4. workorders.events.report.DLT (3 particiones, 3 réplicas, delete, 7 días)
         */
        public Map<String, String> inicializarTopicosDigitalFix() throws Exception {
                List<TopicoCrearDTO> topicosRequeridos = List.of(
                                new TopicoCrearDTO(
                                                "workorders.events",
                                                3,
                                                (short) 3,
                                                "delete",
                                                432_000_000L // 5 días en ms (rango pauta: 3-7 días)
                                ),
                                new TopicoCrearDTO(
                                                "audit.timeline",
                                                3,
                                                (short) 3,
                                                "compact,delete",
                                                1_296_000_000L // 15 días en ms (rango pauta: 14-30 días)
                                ),
                                new TopicoCrearDTO(
                                                "workorders.events.audit.DLT",
                                                3,
                                                (short) 3,
                                                "delete",
                                                604_800_000L // 7 días en ms (rango pauta: 7-14 días)
                                ),
                                new TopicoCrearDTO(
                                                "workorders.events.report.DLT",
                                                3,
                                                (short) 3,
                                                "delete",
                                                604_800_000L // 7 días en ms (rango pauta: 7-14 días)
                                ));

                Set<String> existentes = listarNombresTopicos();
                Map<String, String> resultado = new LinkedHashMap<>();

                for (TopicoCrearDTO dto : topicosRequeridos) {
                        if (existentes.contains(dto.nombre())) {
                                resultado.put(dto.nombre(), "YA_EXISTIA (sin cambios)");
                        } else {
                                crearTopico(dto);
                                resultado.put(dto.nombre(),
                                                "CREADO_EXITOSAMENTE (3 particiones, 3 réplicas, "
                                                                + dto.politicaLimpieza() + ")");
                        }
                }

                return resultado;
        }

        public TopicoDetalleDTO crearTopico(TopicoCrearDTO dto) throws Exception {
                Map<String, String> configuraciones = new HashMap<>();
                // configuraciones
                configuraciones.put(TopicConfig.CLEANUP_POLICY_CONFIG, dto.politicaLimpieza());
                configuraciones.put(TopicConfig.RETENTION_MS_CONFIG, String.valueOf(dto.retencionMs()));
                configuraciones.put(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, "2");// minimo 2 topicos

                // crea nuevo topico
                NewTopic nuevoTopico = new NewTopic(dto.nombre(), dto.particiones(), dto.factorReplicacion())
                                .configs(configuraciones);

                // espera a que se cree el topico
                adminClient.createTopics(Collections.singletonList(nuevoTopico))
                                .all()
                                .get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);

                log.info("Tópico creado en Kafka: {} [particiones={}, réplicas={}, política={}]",
                                dto.nombre(), dto.particiones(), dto.factorReplicacion(), dto.politicaLimpieza());

                return obtenerDetalleTopico(dto.nombre());
        }

        public Set<String> listarNombresTopicos() throws Exception {
                ListTopicsOptions opciones = new ListTopicsOptions().listInternal(false);
                return new TreeSet<>(adminClient.listTopics(opciones)
                                .names()
                                .get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS));
        }

        public TopicoDetalleDTO obtenerDetalleTopico(String nombreTopico) throws Exception {
                // 1. Obtener descripción de particiones, líderes y réplicas
                TopicDescription descripcion = adminClient.describeTopics(Collections.singletonList(nombreTopico))
                                .allTopicNames()
                                .get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS)
                                .get(nombreTopico);

                List<ParticionInfoDTO> particiones = descripcion.partitions().stream()
                                .map(p -> new ParticionInfoDTO(
                                                p.partition(),
                                                formatearNodo(p.leader()),
                                                p.replicas().stream().map(this::formatearNodo).toList(),
                                                p.isr().stream().map(this::formatearNodo).toList()))
                                .toList();

                // 2. Obtener configuraciones activas del tópico (cleanup.policy, retention.ms,
                // etc.)
                ConfigResource recurso = new ConfigResource(ConfigResource.Type.TOPIC, nombreTopico);
                Config config = adminClient.describeConfigs(Collections.singletonList(recurso))
                                .all()
                                .get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS)
                                .get(recurso);

                Map<String, String> configsRelevantes = new LinkedHashMap<>();
                for (ConfigEntry entry : config.entries()) {
                        if (entry.name().equals(TopicConfig.CLEANUP_POLICY_CONFIG)
                                        || entry.name().equals(TopicConfig.RETENTION_MS_CONFIG)
                                        || entry.name().equals(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG)) {
                                configsRelevantes.put(entry.name(), entry.value());
                        }
                }

                return new TopicoDetalleDTO(
                                descripcion.name(),
                                particiones.size(),
                                particiones,
                                configsRelevantes);
        }

        public void eliminarTopico(String nombreTopico) throws Exception {
                adminClient.deleteTopics(Collections.singletonList(nombreTopico))
                                .all()
                                .get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
                log.warn("Tópico eliminado de Kafka: {}", nombreTopico);
        }

        // Obtiene la informacion del broker
        public ClusterInfoDTO obtenerInfoCluster() throws Exception {
                DescribeClusterResult cluster = adminClient.describeCluster();
                String clusterId = cluster.clusterId().get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
                Node controller = cluster.controller().get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
                Collection<Node> nodos = cluster.nodes().get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);

                return new ClusterInfoDTO(
                                clusterId,
                                formatearNodo(controller),
                                nodos.size(),
                                nodos.stream().map(this::formatearNodo).sorted().toList());
        }

        public List<ConsumerGroupInfoDTO> listarConsumerGroups() throws Exception {
                // lista todos los grupos de consumidores
                Collection<ConsumerGroupListing> grupos = adminClient.listConsumerGroups()
                                .all()
                                .get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);

                // retorna los grupos de consumidores
                return grupos.stream()
                                .map(g -> new ConsumerGroupInfoDTO(
                                                g.groupId(),
                                                g.state().map(Enum::name).orElse("DESCONOCIDO")))
                                .toList();
        }

        private String formatearNodo(Node nodo) {
                if (nodo == null)
                        return "SIN_LIDER";
                return "Broker-" + nodo.id() + " (" + nodo.host() + ":" + nodo.port() + ")";
        }
}
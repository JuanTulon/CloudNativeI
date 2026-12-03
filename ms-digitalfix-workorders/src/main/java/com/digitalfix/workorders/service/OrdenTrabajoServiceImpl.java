package com.digitalfix.workorders.service;

import com.digitalfix.workorders.dto.ActualizarEstadoDTO;
import com.digitalfix.workorders.dto.OrdenTrabajoCrearDTO;
import com.digitalfix.workorders.dto.OrdenTrabajoDTO;
import com.digitalfix.workorders.exception.BusinessRuleException;
import com.digitalfix.workorders.exception.ResourceNotFoundException;
import com.digitalfix.workorders.kafka.producer.OrdenKafkaProducer;
import com.digitalfix.workorders.model.EstadoOrden;
import com.digitalfix.workorders.model.OrdenTrabajo;
import com.digitalfix.workorders.rabbitmq.config.RabbitMQConfig;
import com.digitalfix.workorders.rabbitmq.dto.OrdenEventoMensaje;
import com.digitalfix.workorders.rabbitmq.producer.OrdenEventoProducer;
import com.digitalfix.workorders.repository.OrdenTrabajoRepository;
import com.digitalfix.workorders.client.CatalogoClient;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import jakarta.persistence.criteria.Predicate;

@Service
@RequiredArgsConstructor
public class OrdenTrabajoServiceImpl implements OrdenTrabajoService {

    private static final Logger log = LoggerFactory.getLogger(OrdenTrabajoServiceImpl.class);

    private final OrdenTrabajoRepository ordenTrabajoRepository;

    /**
     * Producer RabbitMQ inyectado para publicar eventos de forma asincrona.
     * Al llamar a publicar(), el servicio responde inmediatamente al BFF
     * y el procesamiento (email, despacho, reporte) ocurre en segundo plano.
     */
    private final OrdenEventoProducer ordenEventoProducer;

    /**
     * Producer Kafka inyectado para publicar eventos de dominio hacia Apache Kafka
     * (Auditoria y Reporteria) sin afectar la transaccion de base de datos.
     */
    private final OrdenKafkaProducer ordenKafkaProducer;

    private final CatalogoClient catalogoClient;

    @Override
    public OrdenTrabajoDTO crearOrden(OrdenTrabajoCrearDTO dto) {
        // toma los datos del dto y crea una nueva orden
        OrdenTrabajo orden = OrdenTrabajo.builder()
                .clienteId(dto.getClienteId())
                .servicioId(dto.getServicioId())
                .repuestoId(dto.getRepuestoId())
                .direccion(dto.getDireccion())
                .estado(EstadoOrden.CREADA)
                .build();

        OrdenTrabajo saved = ordenTrabajoRepository.save(orden);
        OrdenTrabajoDTO resultado = mapToDTO(saved);
        ordenKafkaProducer.publicarOrdenCreada(resultado);
        return resultado;
    }

    @Override
    public OrdenTrabajoDTO obtenerOrdenPorId(Integer id) {
        OrdenTrabajo orden = ordenTrabajoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Orden de trabajo no encontrada"));
        return mapToDTO(orden);
    }

    @Override
    public java.util.List<OrdenTrabajoDTO> obtenerTodas() {
        return ordenTrabajoRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(java.util.stream.Collectors.toList());
    }

    @Override
    public java.util.List<OrdenTrabajoDTO> obtenerTodas(
            EstadoOrden estado,
            LocalDateTime desde,
            LocalDateTime hasta) {
        Specification<OrdenTrabajo> filtros = (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (estado != null) {
                predicates.add(criteriaBuilder.equal(root.get("estado"), estado));
            }
            if (desde != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("fechaCreacion"), desde));
            }
            if (hasta != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("fechaCreacion"), hasta));
            }
            query.orderBy(criteriaBuilder.desc(root.get("fechaCreacion")));
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
        return ordenTrabajoRepository.findAll(filtros).stream()
                .map(this::mapToDTO)
                .toList();
    }

    @Override
    @Transactional
    public OrdenTrabajoDTO actualizarEstado(Integer id, ActualizarEstadoDTO dto) {
        OrdenTrabajo orden = ordenTrabajoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Orden de trabajo no encontrada"));

        validarTransicion(orden.getEstado(), dto.getEstado());

        if (dto.getEstado() == EstadoOrden.EN_EJECUCION && orden.getEstado() != EstadoOrden.ASIGNADA) {
            throw new BusinessRuleException("No se puede pasar a EN_EJECUCION sin haber sido ASIGNADA previamente");
        }

        EstadoOrden estadoAnterior = orden.getEstado();
        Integer cantidadDescontada = null;

        if (dto.getEstado() == EstadoOrden.ASIGNADA) {
            if (dto.getTecnicoAsignadoId() != null && !dto.getTecnicoAsignadoId().isBlank()) {
                orden.setTecnicoAsignadoId(dto.getTecnicoAsignadoId());
            } else {
                throw new BusinessRuleException("El técnico asignado es obligatorio");
            }
            if (orden.getRepuestoId() != null) {
                int cantidad = dto.getRepuestoCantidad() == null ? 1 : dto.getRepuestoCantidad();
                if (cantidad <= 0) {
                    throw new BusinessRuleException("La cantidad del repuesto debe ser mayor que cero");
                }
                orden.setRepuestoCantidad(cantidad);
                descontarRepuestoUnaVez(orden, cantidad);
                cantidadDescontada = cantidad;
            }
        }

        orden.setEstado(dto.getEstado());
        OrdenTrabajo updated;
        try {
            updated = ordenTrabajoRepository.save(orden);
        } catch (RuntimeException ex) {
            if (cantidadDescontada != null && Boolean.TRUE.equals(orden.getRepuestoDescontado())) {
                catalogoClient.restaurarStock(
                        orden.getRepuestoId(),
                        cantidadDescontada,
                        orden.getIdOrdenTrabajo().longValue());
                orden.setRepuestoDescontado(false);
            }
            throw ex;
        }

        // -----------------------------------------------------------------
        // Publicacion asincrona de eventos segun la nueva transicion de estado.
        // El servicio responde al BFF de inmediato; los consumidores (notify,
        // report, etc.) procesan en sus propios hilos sin bloquear este request.
        // -----------------------------------------------------------------
        publicarEventosPorEstado(updated, estadoAnterior);

        OrdenTrabajoDTO resultado = mapToDTO(updated);
        ordenKafkaProducer.publicarCambioEstado(resultado, estadoAnterior);

        return resultado;
    }

    /**
     * Decide que eventos publicar segun el estado nuevo de la orden.
     *
     * Reglas del caso:
     *  ASIGNADA          → email al cliente + ticket de despacho al tecnico
     *  EN_DESPLAZAMIENTO → email al cliente (tecnico en camino)
     *  CERRADA           → email al cliente (trabajo cerrado) + generar reporte PDF
     *  CANCELADA         → email al cliente (orden cancelada)
     */
    private void publicarEventosPorEstado(OrdenTrabajo orden, EstadoOrden estadoAnterior) {
        switch (orden.getEstado()) {
            case ASIGNADA -> {
                // Notifica al cliente por email
                ordenEventoProducer.publicar(
                        RabbitMQConfig.RK_EMAIL_SEND,
                        buildEvento("NOTIFICACION_EMAIL", orden, estadoAnterior));

                // Genera ticket de despacho para el tecnico
                ordenEventoProducer.publicar(
                        RabbitMQConfig.RK_DISPATCH_TICKET,
                        buildEvento("TICKET_DESPACHO", orden, estadoAnterior));
            }
            case EN_DESPLAZAMIENTO -> {
                // Notifica al cliente que el tecnico ya va en camino
                ordenEventoProducer.publicar(
                        RabbitMQConfig.RK_EMAIL_SEND,
                        buildEvento("NOTIFICACION_EMAIL", orden, estadoAnterior));
            }
            case CERRADA -> {
                // Notifica al cliente que el trabajo fue completado
                ordenEventoProducer.publicar(
                        RabbitMQConfig.RK_EMAIL_SEND,
                        buildEvento("NOTIFICACION_EMAIL", orden, estadoAnterior));

                // Solicita generacion del informe tecnico / certificado de trabajo
                ordenEventoProducer.publicar(
                        RabbitMQConfig.RK_REPORT_GEN,
                        buildEvento("GENERAR_REPORTE", orden, estadoAnterior));
            }
            case CANCELADA -> {
                // Notifica al cliente que la orden fue cancelada
                ordenEventoProducer.publicar(
                        RabbitMQConfig.RK_EMAIL_SEND,
                        buildEvento("NOTIFICACION_EMAIL", orden, estadoAnterior));
            }
            default -> log.debug("[SERVICE] Estado {} no genera eventos RabbitMQ", orden.getEstado());
        }
    }

    /**
     * Construye el envelope comun con todos los metadatos necesarios.
     *
     * @param type          tipo de evento ("NOTIFICACION_EMAIL", "TICKET_DESPACHO", "GENERAR_REPORTE")
     * @param orden         entidad actualizada con el nuevo estado
     * @param estadoAnterior estado previo a la transicion
     */
    private OrdenEventoMensaje buildEvento(String type, OrdenTrabajo orden, EstadoOrden estadoAnterior) {
        OrdenEventoMensaje evento = new OrdenEventoMensaje();
        evento.setType(type);
        evento.setEventId(UUID.randomUUID().toString());
        evento.setTimestamp(LocalDateTime.now());
        // correlationId = idOrdenTrabajo como String (agrupa todos los eventos de una orden)
        evento.setCorrelationId(String.valueOf(orden.getIdOrdenTrabajo()));
        // traceId: en produccion se propaga desde el header HTTP (MDC/X-B3-TraceId)
        evento.setTraceId(UUID.randomUUID().toString());
        evento.setIdOrdenTrabajo(orden.getIdOrdenTrabajo());
        evento.setClienteId(orden.getClienteId());
        evento.setTecnicoAsignadoId(orden.getTecnicoAsignadoId());
        evento.setEstadoNuevo(orden.getEstado().name());
        evento.setEstadoAnterior(estadoAnterior.name());
        evento.setDireccion(orden.getDireccion());
        return evento;
    }

    private OrdenTrabajoDTO mapToDTO(OrdenTrabajo orden) {
        return OrdenTrabajoDTO.builder()
                .idOrdenTrabajo(orden.getIdOrdenTrabajo())
                .clienteId(orden.getClienteId())
                .servicioId(orden.getServicioId())
                .repuestoId(orden.getRepuestoId())
                .estado(orden.getEstado())
                .direccion(orden.getDireccion())
                .tecnicoAsignadoId(orden.getTecnicoAsignadoId())
                .repuestoCantidad(orden.getRepuestoCantidad())
                .repuestoDescontado(orden.getRepuestoDescontado())
                .fechaCreacion(orden.getFechaCreacion())
                .fechaActualizacion(orden.getFechaActualizacion())
                .build();
    }

    private void validarTransicion(EstadoOrden actual, EstadoOrden nuevo) {
        if (actual == nuevo) {
            throw new BusinessRuleException("La orden ya se encuentra en el estado " + nuevo);
        }
        boolean valida = switch (actual) {
            case CREADA -> nuevo == EstadoOrden.ASIGNADA || nuevo == EstadoOrden.CANCELADA;
            case ASIGNADA -> nuevo == EstadoOrden.EN_DESPLAZAMIENTO
                    || nuevo == EstadoOrden.EN_EJECUCION
                    || nuevo == EstadoOrden.CANCELADA;
            case EN_DESPLAZAMIENTO -> nuevo == EstadoOrden.EN_EJECUCION
                    || nuevo == EstadoOrden.CERRADA
                    || nuevo == EstadoOrden.CANCELADA;
            case EN_EJECUCION -> nuevo == EstadoOrden.CERRADA || nuevo == EstadoOrden.CANCELADA;
            case CERRADA, CANCELADA -> false;
        };
        if (!valida) {
            throw new BusinessRuleException("Transición no permitida: " + actual + " -> " + nuevo);
        }
    }

    private void descontarRepuestoUnaVez(OrdenTrabajo orden, int cantidad) {
        if (Boolean.TRUE.equals(orden.getRepuestoDescontado())) {
            return;
        }
        try {
            catalogoClient.descontarStock(
                    orden.getRepuestoId(),
                    cantidad,
                    orden.getIdOrdenTrabajo().longValue());
            orden.setRepuestoDescontado(true);
        } catch (Exception ex) {
            throw new BusinessRuleException("No se pudo descontar el repuesto al asignar: " + ex.getMessage());
        }
    }
}

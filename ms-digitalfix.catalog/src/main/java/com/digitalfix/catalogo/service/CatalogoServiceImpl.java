package com.digitalfix.catalogo.service;

import com.digitalfix.catalogo.dto.*;
import com.digitalfix.catalogo.exception.*;
import com.digitalfix.catalogo.model.*;
import com.digitalfix.catalogo.repository.*;
import com.digitalfix.catalogo.kafka.CatalogoKafkaProducer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service @RequiredArgsConstructor
public class CatalogoServiceImpl implements CatalogoService {
    private final ServicioRepository servicioRepository;
    private final RepuestoRepository repuestoRepository;
    private final CatalogoKafkaProducer kafkaProducer;

    public List<ServicioDTO> listarServicios() { return servicioRepository.findAll().stream().map(ServicioDTO::from).toList(); }
    public ServicioDTO obtenerServicio(Integer id) { return ServicioDTO.from(servicioRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Servicio no encontrado"))); }
    public ServicioDTO crearServicio(ServicioCrearDTO dto) {
        Servicio s = Servicio.builder().nombre(dto.getNombre()).descripcion(dto.getDescripcion()).tarifa(dto.getTarifa()).activo(true).build();
        Servicio saved = servicioRepository.save(s);
        kafkaProducer.publicar("SERVICIO_CREADO", "SERVICIO", saved.getId(), null,
                "Servicio creado: " + saved.getNombre());
        return ServicioDTO.from(saved);
    }
    public ServicioDTO actualizarServicio(Integer id, ServicioActualizarDTO dto) {
        Servicio s = servicioRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Servicio no encontrado"));
        s.setNombre(dto.getNombre()); s.setDescripcion(dto.getDescripcion()); s.setTarifa(dto.getTarifa()); s.setActivo(dto.getActivo());
        Servicio saved = servicioRepository.save(s);
        kafkaProducer.publicar("SERVICIO_ACTUALIZADO", "SERVICIO", saved.getId(), null,
                "Servicio actualizado: " + saved.getNombre());
        return ServicioDTO.from(saved);
    }
    public List<RepuestoDTO> listarRepuestos() { return repuestoRepository.findAll().stream().map(RepuestoDTO::from).toList(); }
    public RepuestoDTO obtenerRepuesto(Integer id) { return RepuestoDTO.from(repuestoRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Repuesto no encontrado"))); }
    public RepuestoDTO crearRepuesto(RepuestoCrearDTO dto) {
        if (repuestoRepository.existsByCodigo(dto.getCodigo())) throw new BusinessRuleException("Ya existe un repuesto con el código indicado");
        Repuesto r = Repuesto.builder().codigo(dto.getCodigo()).nombre(dto.getNombre()).descripcion(dto.getDescripcion()).stock(dto.getStock()).precio(dto.getPrecio()).activo(true).build();
        Repuesto saved = repuestoRepository.save(r);
        kafkaProducer.publicar("REPUESTO_CREADO", "REPUESTO", saved.getId(), null,
                "Repuesto creado: " + saved.getNombre() + "; stock inicial: " + saved.getStock());
        return RepuestoDTO.from(saved);
    }
    public RepuestoDTO actualizarRepuesto(Integer id, RepuestoActualizarDTO dto) {
        Repuesto r = repuestoRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Repuesto no encontrado"));
        if (!r.getCodigo().equals(dto.getCodigo()) && repuestoRepository.existsByCodigo(dto.getCodigo())) throw new BusinessRuleException("Ya existe un repuesto con el código indicado");
        Integer stockAnterior = r.getStock();
        r.setCodigo(dto.getCodigo()); r.setNombre(dto.getNombre()); r.setDescripcion(dto.getDescripcion()); r.setStock(dto.getStock()); r.setPrecio(dto.getPrecio()); r.setActivo(dto.getActivo());
        Repuesto saved = repuestoRepository.save(r);
        String tipoEvento = stockAnterior.equals(saved.getStock()) ? "REPUESTO_ACTUALIZADO" : "STOCK_ACTUALIZADO";
        String detalles = stockAnterior.equals(saved.getStock())
                ? "Repuesto actualizado: " + saved.getNombre()
                : "Stock de " + saved.getNombre() + ": " + stockAnterior + " -> " + saved.getStock();
        kafkaProducer.publicar(tipoEvento, "REPUESTO", saved.getId(), null, detalles);
        return RepuestoDTO.from(saved);
    }

    @Override
    @Transactional
    public RepuestoDTO descontarStock(Integer id, Integer cantidad, Long ordenId) {
        if (cantidad == null || cantidad <= 0) {
            throw new BusinessRuleException("La cantidad a descontar debe ser mayor que cero");
        }
        Repuesto r = repuestoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Repuesto no encontrado"));
        if (!r.getActivo()) {
            throw new BusinessRuleException("El repuesto no está activo");
        }
        if (r.getStock() < cantidad) {
            throw new BusinessRuleException("Stock insuficiente");
        }
        Integer stockAnterior = r.getStock();
        r.setStock(stockAnterior - cantidad);
        Repuesto saved = repuestoRepository.save(r);
        kafkaProducer.publicar("STOCK_DESCONTADO", "REPUESTO", saved.getId(), ordenId,
                "Stock de " + saved.getNombre() + ": " + stockAnterior + " -> " + saved.getStock()
                        + " (cantidad descontada: " + cantidad + ")");
        return RepuestoDTO.from(saved);
    }

    @Override
    @Transactional
    public RepuestoDTO restaurarStock(Integer id, Integer cantidad, Long ordenId) {
        if (cantidad == null || cantidad <= 0) {
            throw new BusinessRuleException("La cantidad a restaurar debe ser mayor que cero");
        }
        Repuesto r = repuestoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Repuesto no encontrado"));
        Integer stockAnterior = r.getStock();
        r.setStock(stockAnterior + cantidad);
        Repuesto saved = repuestoRepository.save(r);
        kafkaProducer.publicar("STOCK_RESTAURADO", "REPUESTO", saved.getId(), ordenId,
                "Stock de " + saved.getNombre() + ": " + stockAnterior + " -> " + saved.getStock()
                        + " (cantidad restaurada: " + cantidad + ")");
        return RepuestoDTO.from(saved);
    }
}

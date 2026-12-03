package com.digitalfix.audit.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "audit_timeline", indexes = @Index(name="ix_audit_order", columnList="ordenId"))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable=false, unique=true)
    private String eventId;
    private String tipoEvento;
    private LocalDateTime timestamp;
    private Long ordenId;
    private String estadoAnterior;
    private String estadoNuevo;
    private String actor;
    private String origen;
    private String recursoTipo;
    private String recursoId;
    @Column(length = 2000)
    private String detalles;
}

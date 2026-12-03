package com.digitalfix.report.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name="report_metrics")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ReportMetric {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @Column(nullable=false, unique=true)
    private String eventId;
    private Long ordenId;
    private Integer serviceId;
    private String tipoEvento;
    private String estadoNuevo;
    private LocalDateTime timestamp;
}

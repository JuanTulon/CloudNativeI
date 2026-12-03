package com.digitalfix.report.repository;

import com.digitalfix.report.model.ReportMetric;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

public interface ReportMetricRepository extends JpaRepository<ReportMetric, Long> {
    Optional<ReportMetric> findByEventId(String eventId);
    long countByTimestampAfter(LocalDateTime timestamp);

    @Query("""
            select count(r)
            from ReportMetric r
            where r.id in (
                select max(latest.id)
                from ReportMetric latest
                where latest.ordenId is not null and latest.estadoNuevo is not null
                group by latest.ordenId
            )
            and r.estadoNuevo in :states
            """)
    long countOrdersByLatestState(@Param("states") List<String> states);

    @Query("""
            select r.serviceId, count(distinct r.ordenId)
            from ReportMetric r
            where r.tipoEvento = 'ORDEN_CREADA'
                and r.ordenId is not null
                and r.serviceId is not null
                and r.timestamp >= :since
            group by r.serviceId
            order by count(distinct r.ordenId) desc
            """)
    List<Object[]> topServices(@Param("since") LocalDateTime since);

    @Query("""
            select r.ordenId, min(r.timestamp)
            from ReportMetric r
            where r.tipoEvento = 'ORDEN_CREADA'
                and r.ordenId is not null
            group by r.ordenId
            """)
    List<Object[]> orderCreationTimes();

    @Query("""
            select r.ordenId, min(r.timestamp)
            from ReportMetric r
            where r.estadoNuevo = 'CERRADA'
                and r.ordenId is not null
                and r.timestamp >= :since
            group by r.ordenId
            """)
    List<Object[]> orderClosureTimes(@Param("since") LocalDateTime since);
}

package com.digitalfix.audit.repository;

import com.digitalfix.audit.model.AuditEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {
    Optional<AuditEvent> findByEventId(String eventId);
    List<AuditEvent> findAllByOrderByTimestampDesc();
    List<AuditEvent> findByOrdenIdOrderByTimestampDesc(Long ordenId);
}

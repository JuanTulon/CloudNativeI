package com.digitalfix.audit.controller;

import com.digitalfix.audit.model.AuditEvent;
import com.digitalfix.audit.repository.AuditEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
public class AuditController {
    private final AuditEventRepository repository;

    @GetMapping("/timeline")
    public List<AuditEvent> timeline() {
        return repository.findAllByOrderByTimestampDesc();
    }

    @GetMapping("/orders/{ordenId}")
    public List<AuditEvent> timelineByOrder(@PathVariable Long ordenId) {
        return repository.findByOrdenIdOrderByTimestampDesc(ordenId);
    }
}

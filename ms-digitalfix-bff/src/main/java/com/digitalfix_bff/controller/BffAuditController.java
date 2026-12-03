package com.digitalfix_bff.controller;

import com.digitalfix_bff.client.AuditClient;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
public class BffAuditController {
    private final AuditClient auditClient;

    @GetMapping("/timeline")
    @PreAuthorize("hasAnyRole('Admin','Auditor')")
    public List<Map<String,Object>> timeline() { return auditClient.timeline(); }

    @GetMapping("/orders/{ordenId}")
    @PreAuthorize("hasAnyRole('Admin','Auditor')")
    public List<Map<String,Object>> timelineByOrder(@PathVariable Long ordenId) {
        return auditClient.timelineByOrder(ordenId);
    }
}

package com.digitalfix_bff.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.List;
import java.util.Map;

@FeignClient(name="audit-service", url="${AUDIT_URL:http://localhost:8087}", configuration=com.digitalfix_bff.config.FeignClientConfig.class)
public interface AuditClient {
    @GetMapping("/api/audit/timeline")
    List<Map<String, Object>> timeline();

    @GetMapping("/api/audit/orders/{ordenId}")
    List<Map<String, Object>> timelineByOrder(@PathVariable("ordenId") Long ordenId);
}

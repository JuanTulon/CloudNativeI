package com.digitalfix_bff.controller;

import com.digitalfix_bff.client.ReportClient;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/report")
@RequiredArgsConstructor
public class BffReportController {
    private final ReportClient reportClient;

    @GetMapping("/kpis")
    @PreAuthorize("hasRole('Admin')")
    public Map<String,Object> kpis(@RequestParam(defaultValue="last24h") String range) {
        return reportClient.kpis(range);
    }

    @GetMapping("/top-services")
    @PreAuthorize("hasRole('Admin')")
    public List<Map<String,Object>> topServices(@RequestParam(defaultValue="last7d") String range) {
        return reportClient.topServices(range);
    }
}

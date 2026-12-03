package com.digitalfix_bff.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;
import java.util.Map;

@FeignClient(name="report-service", url="${REPORT_URL:http://localhost:8088}", configuration=com.digitalfix_bff.config.FeignClientConfig.class)
public interface ReportClient {
    @GetMapping("/api/report/kpis")
    Map<String, Object> kpis(@RequestParam("range") String range);

    @GetMapping("/api/report/top-services")
    List<Map<String, Object>> topServices(@RequestParam("range") String range);
}

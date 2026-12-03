package com.digitalfix.report.controller;

import com.digitalfix.report.repository.ReportMetricRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import org.springframework.web.bind.annotation.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/report")
@RequiredArgsConstructor
public class ReportController {
    private final ReportMetricRepository repository;

    @GetMapping("/kpis")
    public Map<String, Object> kpis(@RequestParam(defaultValue="last24h") String range) {
        LocalDateTime since = rangeStart(range);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("range", range);
        result.put("totalEvents", repository.countByTimestampAfter(since));
        result.put("activeOrders", repository.countOrdersByLatestState(
                List.of("CREADA", "ASIGNADA", "EN_DESPLAZAMIENTO", "EN_EJECUCION")));
        result.put("closedOrders", repository.countOrdersByLatestState(List.of("CERRADA")));
        result.put("cancelledOrders", repository.countOrdersByLatestState(List.of("CANCELADA")));
        result.put("averageResolutionMinutes", averageResolutionMinutes(since));
        return result;
    }

    @GetMapping("/top-services")
    public List<Map<String, Object>> topServices(@RequestParam(defaultValue="last7d") String range) {
        LocalDateTime since = rangeStart(range);
        return repository.topServices(since).stream().map(row -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("serviceId", row[0]);
            item.put("orders", row[1]);
            item.put("range", range);
            return item;
        }).toList();
    }

    private double averageResolutionMinutes(LocalDateTime since) {
        Map<Long, LocalDateTime> createdAtByOrder = new HashMap<>();
        for (Object[] row : repository.orderCreationTimes()) {
            createdAtByOrder.put((Long) row[0], (LocalDateTime) row[1]);
        }

        long totalMinutes = 0;
        long resolvedOrders = 0;
        for (Object[] row : repository.orderClosureTimes(since)) {
            LocalDateTime createdAt = createdAtByOrder.get((Long) row[0]);
            LocalDateTime closedAt = (LocalDateTime) row[1];
            if (createdAt != null && !closedAt.isBefore(createdAt)) {
                totalMinutes += Duration.between(createdAt, closedAt).toMinutes();
                resolvedOrders++;
            }
        }
        return resolvedOrders == 0 ? 0 : (double) totalMinutes / resolvedOrders;
    }

    private LocalDateTime rangeStart(String range) {
        LocalDateTime now = LocalDateTime.now();
        return switch (range) {
            case "last24h" -> now.minusHours(24);
            case "last7d" -> now.minusDays(7);
            case "last30d" -> now.minusDays(30);
            case "all" -> LocalDateTime.of(1, 1, 1, 0, 0);
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rango de reporte no válido");
        };
    }
}

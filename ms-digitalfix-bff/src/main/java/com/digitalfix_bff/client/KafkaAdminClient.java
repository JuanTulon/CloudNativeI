package com.digitalfix_bff.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import java.util.Map;
import java.util.Set;

@FeignClient(name="kafka-admin", url="${KAFKA_ADMIN_URL:http://localhost:8085}", configuration=com.digitalfix_bff.config.FeignClientConfig.class)
public interface KafkaAdminClient {
    @GetMapping("/api/kafka-admin/cluster")
    Map<String, Object> cluster();

    @GetMapping("/api/kafka-admin/topics")
    Set<String> topics();

    @PostMapping("/api/kafka-admin/topics/bootstrap")
    Map<String, String> bootstrap();
}

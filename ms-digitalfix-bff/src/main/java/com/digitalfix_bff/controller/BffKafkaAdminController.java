package com.digitalfix_bff.controller;

import com.digitalfix_bff.client.KafkaAdminClient;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/kafka")
@RequiredArgsConstructor
public class BffKafkaAdminController {
    private final KafkaAdminClient kafkaAdminClient;

    @GetMapping("/cluster")
    @PreAuthorize("hasRole('Admin')")
    public Map<String,Object> cluster() { return kafkaAdminClient.cluster(); }

    @GetMapping("/topics")
    @PreAuthorize("hasRole('Admin')")
    public Set<String> topics() { return kafkaAdminClient.topics(); }

    @PostMapping("/topics/bootstrap")
    @PreAuthorize("hasRole('Admin')")
    public Map<String,String> bootstrap() { return kafkaAdminClient.bootstrap(); }
}

package com.digitalfix.audit;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.kafka.annotation.EnableKafka;

@SpringBootApplication
@EnableKafka
public class MsDigitalfixAuditApplication {
    public static void main(String[] args) {
        SpringApplication.run(MsDigitalfixAuditApplication.class, args);
    }
}

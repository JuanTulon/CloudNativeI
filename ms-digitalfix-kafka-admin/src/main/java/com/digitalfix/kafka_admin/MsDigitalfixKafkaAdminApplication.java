package com.digitalfix.kafka_admin;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Clase principal del microservicio administrador de Apache Kafka para
 * DigitalFix.
 */
@SpringBootApplication
public class MsDigitalfixKafkaAdminApplication {

    public static void main(String[] args) {
        SpringApplication.run(MsDigitalfixKafkaAdminApplication.class, args);
    }
}

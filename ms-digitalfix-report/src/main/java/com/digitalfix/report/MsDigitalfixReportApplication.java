package com.digitalfix.report;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.kafka.annotation.EnableKafka;

@SpringBootApplication
@EnableKafka
public class MsDigitalfixReportApplication {
    public static void main(String[] args) {
        SpringApplication.run(MsDigitalfixReportApplication.class, args);
    }
}

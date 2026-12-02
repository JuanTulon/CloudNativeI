package com.digitalfix.kafka_admin.config;

import org.apache.kafka.clients.admin.AdminClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaAdmin;

/**
 * Configuración del cliente administrativo de Apache Kafka.
 */
@Configuration
public class KafkaAdminConfig {

    /**
     * Expone el bean {@link AdminClient} usando las propiedades administradas por
     * Spring Kafka.
     * 
     * @param kafkaAdmin configuración base de KafkaAdmin autoconfigurada por Spring
     * @return instancia de AdminClient cerrada automáticamente al apagar elcontexto
     */

    // garantiza que, cuando detengas el microservicio, Spring cierre ordenadamente
    // los sockets TCP abiertos contra los brokers de Kafka sin dejar conexiones
    // colgadas.
    @Bean(destroyMethod = "close")
    public AdminClient adminClient(KafkaAdmin kafkaAdmin) {
        return AdminClient.create(kafkaAdmin.getConfigurationProperties());
    }
}

package com.itsblyo.andespay.pruebas;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.itsblyo.andespay.mensajeria.Sobre;
import java.time.Instant;
import java.util.UUID;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.kafka.KafkaContainer;

@TestConfiguration(proxyBeanMethods = false)
public class Contenedores {

    @Bean
    @ServiceConnection
    PostgreSQLContainer<?> postgres() {
        return new PostgreSQLContainer<>("postgres:17-alpine");
    }

    @Bean
    @ServiceConnection
    KafkaContainer kafka() {
        return new KafkaContainer("apache/kafka:3.9.1");
    }

    /** Arma un mensaje igual al que publicaría otro servicio. */
    public static String mensaje(ObjectMapper json, Object evento) {
        try {
            return json.writeValueAsString(new Sobre(UUID.randomUUID(), evento.getClass().getSimpleName(),
                    Instant.now(), json.valueToTree(evento)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}

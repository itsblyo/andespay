package com.itsblyo.andespay.mensajeria;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.JdbcClientAutoConfiguration;
import org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.backoff.ExponentialBackOff;

@AutoConfiguration(after = {JdbcClientAutoConfiguration.class, KafkaAutoConfiguration.class})
@EnableScheduling
public class MensajeriaAutoConfiguracion {

    @Bean
    Outbox outbox(JdbcClient jdbc, ObjectMapper json) {
        return new Outbox(jdbc, json);
    }

    @Bean
    Receptor receptor(JdbcClient jdbc, ObjectMapper json) {
        return new Receptor(jdbc, json);
    }

    @Bean
    RelevoOutbox relevoOutbox(JdbcClient jdbc, KafkaTemplate<String, String> kafka, PlatformTransactionManager tx) {
        return new RelevoOutbox(jdbc, kafka, new TransactionTemplate(tx));
    }

    @Bean
    KafkaAdmin.NewTopics temas() {
        return new KafkaAdmin.NewTopics(tema(Eventos.TEMA_PEDIDOS), tema(Eventos.TEMA_INVENTARIO),
                tema(Eventos.TEMA_PAGOS));
    }

    private static NewTopic tema(String nombre) {
        return TopicBuilder.name(nombre).partitions(3).replicas(1).build();
    }

    /** Reintenta con pausas crecientes; lo que no se puede procesar termina en "<tema>-dlt". */
    @Bean
    DefaultErrorHandler manejadorErrores(KafkaTemplate<String, String> kafka) {
        var pausas = new ExponentialBackOff(500, 2);
        pausas.setMaxElapsedTime(15_000);
        var manejador = new DefaultErrorHandler(new DeadLetterPublishingRecoverer(kafka), pausas);
        manejador.addNotRetryableExceptions(Receptor.MensajeInvalido.class);
        return manejador;
    }
}

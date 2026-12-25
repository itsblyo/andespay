package com.itsblyo.andespay.mensajeria;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Guarda el evento en la misma transacción que el cambio de negocio.
 * Si la transacción falla, el evento tampoco existe: nunca se anuncia algo que no pasó.
 */
public class Outbox {

    private final JdbcClient jdbc;
    private final ObjectMapper json;

    public Outbox(JdbcClient jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void publicar(String tema, UUID clave, Object evento) {
        var sobre = new Sobre(UUID.randomUUID(), evento.getClass().getSimpleName(), Instant.now(),
                json.valueToTree(evento));
        try {
            jdbc.sql("insert into outbox (id, tema, clave, contenido) values (?, ?, ?, ?)")
                    .params(sobre.id(), tema, clave.toString(), json.writeValueAsString(sobre))
                    .update();
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Evento no serializable: " + sobre.tipo(), e);
        }
    }
}

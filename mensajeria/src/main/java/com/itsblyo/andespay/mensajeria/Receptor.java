package com.itsblyo.andespay.mensajeria;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.function.Consumer;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

/** Procesa cada evento una sola vez, aunque Kafka lo entregue varias. */
public class Receptor {

    private final JdbcClient jdbc;
    private final ObjectMapper json;

    public Receptor(JdbcClient jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    /** El registro del evento y su efecto se confirman juntos, en la misma transacción. */
    @Transactional
    public void recibir(String contenido, Consumer<Sobre> accion) {
        Sobre sobre;
        try {
            sobre = json.readValue(contenido, Sobre.class);
        } catch (JsonProcessingException e) {
            throw new MensajeInvalido(e);
        }
        int nuevo = jdbc.sql("insert into evento_procesado (id) values (?) on conflict do nothing")
                .param(sobre.id()).update();
        if (nuevo == 1) {
            accion.accept(sobre);
        }
    }

    public <T> T leer(Sobre sobre, Class<T> tipo) {
        return json.convertValue(sobre.datos(), tipo);
    }

    /** Reintentar no lo arregla: va directo a la cola de mensajes muertos. */
    public static class MensajeInvalido extends RuntimeException {
        public MensajeInvalido(Throwable causa) {
            super("Mensaje con formato inválido", causa);
        }
    }
}

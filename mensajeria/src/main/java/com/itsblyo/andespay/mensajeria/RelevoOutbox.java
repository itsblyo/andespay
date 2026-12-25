package com.itsblyo.andespay.mensajeria;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Lleva los eventos pendientes a Kafka.
 *
 * <p>Un bloqueo asesor de PostgreSQL deja trabajar a una sola réplica por servicio, y así se
 * respeta el orden. Si Kafka no confirma, la fila sigue pendiente y se reintenta: la entrega
 * es "al menos una vez", y por eso los consumidores descartan repetidos.
 */
public class RelevoOutbox {

    private static final Logger log = LoggerFactory.getLogger(RelevoOutbox.class);
    private static final long BLOQUEO = 7_201_001L;

    private final JdbcClient jdbc;
    private final KafkaTemplate<String, String> kafka;
    private final TransactionTemplate transaccion;

    public RelevoOutbox(JdbcClient jdbc, KafkaTemplate<String, String> kafka, TransactionTemplate transaccion) {
        this.jdbc = jdbc;
        this.kafka = kafka;
        this.transaccion = transaccion;
    }

    private record Pendiente(UUID id, String tema, String clave, String contenido) {
    }

    @Scheduled(fixedDelayString = "${andespay.outbox.intervalo:300}")
    public void enviarPendientes() {
        try {
            transaccion.executeWithoutResult(estado -> enviarLote());
        } catch (Exception e) {
            log.warn("No se pudo vaciar el outbox, se reintentará: {}", e.getMessage());
        }
    }

    private void enviarLote() {
        boolean turno = jdbc.sql("select pg_try_advisory_xact_lock(?)").param(BLOQUEO)
                .query(Boolean.class).single();
        if (!turno) {
            return;
        }
        List<Pendiente> lote = jdbc.sql("""
                select id, tema, clave, contenido from outbox
                where enviado_en is null order by secuencia limit 100
                """).query(Pendiente.class).list();
        for (Pendiente p : lote) {
            try {
                kafka.send(p.tema(), p.clave(), p.contenido()).get(10, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                // Lo ya enviado se confirma; desde aquí se reintenta en la próxima vuelta
                log.warn("Kafka no confirmó {}: {}", p.id(), e.getMessage());
                return;
            }
            jdbc.sql("update outbox set enviado_en = now() where id = ?").param(p.id()).update();
        }
    }
}

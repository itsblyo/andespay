package com.itsblyo.andespay.pagos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.itsblyo.andespay.mensajeria.Eventos;
import com.itsblyo.andespay.pruebas.Contenedores;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;

@SpringBootTest(properties = "JWT_SECRETO=secreto-solo-para-pruebas-automaticas-1234")
@Import(Contenedores.class)
class PagosTest {

    @Autowired
    KafkaTemplate<String, String> kafka;
    @Autowired
    ObjectMapper json;
    @Autowired
    JdbcClient jdbc;

    @Test
    void cobraUnaSolaVezAunqueLlegueDosVeces() throws Exception {
        var pedido = UUID.randomUUID();
        var evento = new Eventos.StockReservado(pedido, "tok_aprobado", new BigDecimal("57.80"));

        // Dos mensajes con id distinto: aquí protege la regla de negocio, no solo el filtro de repetidos
        kafka.send(Eventos.TEMA_INVENTARIO, pedido.toString(), Contenedores.mensaje(json, evento)).get();
        kafka.send(Eventos.TEMA_INVENTARIO, pedido.toString(), Contenedores.mensaje(json, evento)).get();

        esperarProcesados(pedido, 2);
        assertThat(contar("select count(*) from pago where pedido_id = ?", pedido)).isEqualTo(1);
        assertThat(contar("select count(*) from outbox where clave = ?::text", pedido)).isEqualTo(1);
        // El evento salió de la base y Kafka confirmó que lo recibió
        await().atMost(Duration.ofSeconds(15)).until(() -> contar(
                "select count(*) from outbox where clave = ?::text and enviado_en is not null", pedido) == 1);
    }

    @Test
    void avisaCuandoElPagoSeRechaza() throws Exception {
        var pedido = UUID.randomUUID();
        kafka.send(Eventos.TEMA_INVENTARIO, pedido.toString(), Contenedores.mensaje(json,
                new Eventos.StockReservado(pedido, "tok_sin_fondos", new BigDecimal("10.00")))).get();

        await().atMost(Duration.ofSeconds(30)).until(() -> contar("""
                select count(*) from outbox where clave = ?::text and contenido like '%PagoRechazado%'""", pedido) == 1);
    }

    private void esperarProcesados(UUID pedido, long minimo) {
        await().atMost(Duration.ofSeconds(30)).until(() -> jdbc.sql("select count(*) from evento_procesado")
                .query(Long.class).single() >= minimo
                && contar("select count(*) from pago where pedido_id = ?", pedido) == 1);
    }

    private long contar(String sql, UUID pedido) {
        return jdbc.sql(sql).param(pedido).query(Long.class).single();
    }
}

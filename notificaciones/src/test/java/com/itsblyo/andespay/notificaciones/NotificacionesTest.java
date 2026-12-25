package com.itsblyo.andespay.notificaciones;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.itsblyo.andespay.mensajeria.Eventos;
import com.itsblyo.andespay.pruebas.Contenedores;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "JWT_SECRETO=secreto-solo-para-pruebas-automaticas-1234")
@AutoConfigureMockMvc
@Import(Contenedores.class)
class NotificacionesTest {

    @Autowired
    MockMvc web;
    @Autowired
    KafkaTemplate<String, String> kafka;
    @Autowired
    ObjectMapper json;
    @Autowired
    JdbcClient jdbc;

    @Test
    void unMensajeRotoVaAparteYNoDetieneALosDemas() throws Exception {
        var pedido = UUID.randomUUID();
        kafka.send(Eventos.TEMA_PEDIDOS, pedido.toString(), "esto no es JSON").get();
        kafka.send(Eventos.TEMA_PEDIDOS, pedido.toString(), Contenedores.mensaje(json,
                new Eventos.PedidoActualizado(pedido, "ana", "PAGADO", null))).get();

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(
                jdbc.sql("select count(*) from notificacion").query(Long.class).single()).isEqualTo(1));
        web.perform(get("/api/notificaciones").with(jwt().jwt(j -> j.subject("ana"))))
                .andExpect(jsonPath("$[0].pedidoId").value(pedido.toString()));
        web.perform(get("/api/notificaciones").with(jwt().jwt(j -> j.subject("luis"))))
                .andExpect(jsonPath("$").isEmpty());
    }
}

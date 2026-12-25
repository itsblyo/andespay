package com.itsblyo.andespay.pedidos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.itsblyo.andespay.mensajeria.Eventos;
import com.itsblyo.andespay.pruebas.Contenedores;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "JWT_SECRETO=secreto-solo-para-pruebas-automaticas-1234")
@AutoConfigureMockMvc
@Import(Contenedores.class)
class PedidosTest {

    private static final String CUERPO = """
            {"lineas":[{"sku":"CAFE-250","cantidad":2}],"tokenPago":"tok_aprobado"}""";

    @Autowired
    MockMvc web;
    @Autowired
    ObjectMapper json;
    @Autowired
    KafkaTemplate<String, String> kafka;
    @Autowired
    JdbcClient jdbc;

    @Test
    void repetirLaClaveNoCreaOtroPedido() throws Exception {
        UUID primero = crear("ana", "clave-1", 202);
        UUID segundo = crear("ana", "clave-1", 200);

        assertThat(segundo).isEqualTo(primero);
        assertThat(crear("luis", "clave-1", 202)).isNotEqualTo(primero);
    }

    @Test
    void elPedidoQuedaPagadoYElEventoRepetidoSeIgnora() throws Exception {
        UUID id = crear("ana", "clave-pago", 202);
        var aprobado = Contenedores.mensaje(json, new Eventos.PagoAprobado(id, UUID.randomUUID(), new BigDecimal("57.80")));

        kafka.send(Eventos.TEMA_PAGOS, id.toString(), aprobado).get();
        kafka.send(Eventos.TEMA_PAGOS, id.toString(), aprobado).get();
        kafka.send(Eventos.TEMA_PAGOS, id.toString(),
                Contenedores.mensaje(json, new Eventos.PagoRechazado(id, "llegó tarde"))).get();

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(
                jdbc.sql("select count(*) from evento_procesado").query(Long.class).single()).isEqualTo(2));
        web.perform(get("/api/pedidos/" + id).with(jwt().jwt(j -> j.subject("ana"))))
                .andExpect(jsonPath("$.estado").value("PAGADO"))
                .andExpect(jsonPath("$.total").value(57.80));
        assertThat(jdbc.sql("select count(*) from outbox where clave = ? and contenido like '%PedidoActualizado%'")
                .param(id.toString()).query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void nadieVeLosPedidosDeOtraPersona() throws Exception {
        UUID id = crear("ana", "clave-privada", 202);

        web.perform(get("/api/pedidos/" + id).with(jwt().jwt(j -> j.subject("luis")))).andExpect(status().isNotFound());
        web.perform(get("/api/pedidos/" + id)).andExpect(status().isUnauthorized());
    }

    @Test
    void rechazaCantidadesInvalidas() throws Exception {
        web.perform(post("/api/pedidos").with(jwt()).header("Idempotency-Key", "x")
                        .contentType(MediaType.APPLICATION_JSON).content(CUERPO.replace(":2", ":0")))
                .andExpect(status().isBadRequest());
    }

    private UUID crear(String cliente, String clave, int esperado) throws Exception {
        var respuesta = web.perform(post("/api/pedidos").with(jwt().jwt(j -> j.subject(cliente)))
                        .header("Idempotency-Key", clave).contentType(MediaType.APPLICATION_JSON).content(CUERPO))
                .andExpect(status().is(esperado)).andReturn().getResponse().getContentAsString();
        return UUID.fromString(json.readTree(respuesta).get("id").asText());
    }
}

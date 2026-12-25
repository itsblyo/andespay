package com.itsblyo.andespay.gateway;

import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = RANDOM_PORT, properties = {
        "JWT_SECRETO=secreto-solo-para-pruebas-automaticas-1234",
        "DEMO_USUARIO=ana", "DEMO_CLAVE=clave-de-prueba"})
class AccesoTest {

    @Autowired
    WebTestClient web;

    @Test
    void entregaTokenConCredencialesCorrectas() {
        pedirToken("clave-de-prueba").expectStatus().isOk().expectBody().jsonPath("$.token").isNotEmpty();
    }

    @Test
    void rechazaClaveIncorrecta() {
        pedirToken("otra-clave").expectStatus().isUnauthorized();
    }

    @Test
    void losPedidosExigenToken() {
        web.get().uri("/api/pedidos").exchange().expectStatus().isUnauthorized();
    }

    private WebTestClient.ResponseSpec pedirToken(String clave) {
        return web.post().uri("/auth/token").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("usuario", "ana", "clave", clave)).exchange();
    }
}

package com.itsblyo.andespay.notificaciones;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Notificaciones", description = "Avisos para el cliente")
@RestController
@RequestMapping("/api/notificaciones")
class NotificacionController {

    private final JdbcClient jdbc;

    NotificacionController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    record Notificacion(long id, UUID pedidoId, String texto, Instant creadaEn) {
    }

    @Operation(summary = "Ver los últimos 50 avisos propios")
    @GetMapping
    List<Notificacion> listar(Principal cliente) {
        return jdbc.sql("""
                        select id, pedido_id, texto, creada_en from notificacion
                        where cliente_id = ? order by id desc limit 50
                        """).param(cliente.getName())
                .query((fila, n) -> new Notificacion(fila.getLong("id"), fila.getObject("pedido_id", UUID.class),
                        fila.getString("texto"), fila.getTimestamp("creada_en").toInstant())).list();
    }
}

package com.itsblyo.andespay.notificaciones;

import com.itsblyo.andespay.mensajeria.Eventos;
import com.itsblyo.andespay.mensajeria.Eventos.PedidoActualizado;
import com.itsblyo.andespay.mensajeria.Receptor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class EscuchaNotificaciones {

    private final Receptor receptor;
    private final JdbcClient jdbc;

    EscuchaNotificaciones(Receptor receptor, JdbcClient jdbc) {
        this.receptor = receptor;
        this.jdbc = jdbc;
    }

    @KafkaListener(topics = Eventos.TEMA_PEDIDOS)
    void alRecibir(String contenido) {
        receptor.recibir(contenido, sobre -> {
            if ("PedidoActualizado".equals(sobre.tipo())) {
                var e = receptor.leer(sobre, PedidoActualizado.class);
                jdbc.sql("insert into notificacion (cliente_id, pedido_id, texto) values (?, ?, ?)")
                        .params(e.clienteId(), e.pedidoId(), texto(e)).update();
            }
        });
    }

    static String texto(PedidoActualizado e) {
        return switch (e.estado()) {
            case "RESERVADO" -> "Separamos tus productos y estamos procesando el pago.";
            case "PAGADO" -> "Recibimos tu pago. ¡Gracias por tu compra!";
            case "RECHAZADO" -> "No pudimos tomar tu pedido: " + e.motivo() + ".";
            case "CANCELADO" -> "El pago no se completó: " + e.motivo() + ". No se hizo ningún cobro.";
            default -> "Tu pedido cambió a " + e.estado() + ".";
        };
    }
}

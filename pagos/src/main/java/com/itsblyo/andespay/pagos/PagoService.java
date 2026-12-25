package com.itsblyo.andespay.pagos;

import com.itsblyo.andespay.mensajeria.Eventos;
import com.itsblyo.andespay.mensajeria.Eventos.StockReservado;
import com.itsblyo.andespay.mensajeria.Outbox;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class PagoService {

    private final JdbcClient jdbc;
    private final Pasarela pasarela;
    private final Outbox outbox;
    private final MeterRegistry metricas;

    PagoService(JdbcClient jdbc, Pasarela pasarela, Outbox outbox, MeterRegistry metricas) {
        this.jdbc = jdbc;
        this.pasarela = pasarela;
        this.outbox = outbox;
        this.metricas = metricas;
    }

    @Transactional
    void cobrar(StockReservado reserva) {
        boolean cobrado = jdbc.sql("select exists (select 1 from pago where pedido_id = ?)")
                .param(reserva.pedidoId()).query(Boolean.class).single();
        if (cobrado) {
            return;
        }
        var resultado = pasarela.cobrar(reserva.pedidoId(), reserva.tokenPago(), reserva.total());
        var id = UUID.randomUUID();
        var estado = resultado.aprobado() ? "APROBADO" : "RECHAZADO";
        jdbc.sql("insert into pago (id, pedido_id, monto, estado, motivo) values (?, ?, ?, ?, ?)")
                .params(id, reserva.pedidoId(), reserva.total(), estado, resultado.motivo()).update();
        outbox.publicar(Eventos.TEMA_PAGOS, reserva.pedidoId(), resultado.aprobado()
                ? new Eventos.PagoAprobado(reserva.pedidoId(), id, reserva.total())
                : new Eventos.PagoRechazado(reserva.pedidoId(), resultado.motivo()));
        metricas.counter("andespay.pagos", "estado", estado).increment();
    }
}

package com.itsblyo.andespay.inventario;

import com.itsblyo.andespay.mensajeria.Eventos;
import com.itsblyo.andespay.mensajeria.Eventos.Linea;
import com.itsblyo.andespay.mensajeria.Eventos.PedidoCreado;
import com.itsblyo.andespay.mensajeria.Outbox;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ReservaService {

    private final JdbcClient jdbc;
    private final Outbox outbox;

    ReservaService(JdbcClient jdbc, Outbox outbox) {
        this.jdbc = jdbc;
        this.outbox = outbox;
    }

    private record Existencia(BigDecimal precio, int disponible) {
    }

    /** Reserva todo el pedido o nada. */
    @Transactional
    void reservar(PedidoCreado pedido) {
        // Bloquear siempre en el mismo orden evita que dos pedidos se esperen entre sí
        List<Linea> lineas = pedido.lineas().stream().sorted(Comparator.comparing(Linea::sku)).toList();
        BigDecimal total = BigDecimal.ZERO;
        for (Linea linea : lineas) {
            var existencia = jdbc.sql("select precio, disponible from producto where sku = ? for update")
                    .param(linea.sku()).query(Existencia.class).optional();
            if (existencia.isEmpty() || existencia.get().disponible() < linea.cantidad()) {
                var motivo = existencia.isEmpty() ? "No existe el producto " : "Sin stock suficiente de ";
                outbox.publicar(Eventos.TEMA_INVENTARIO, pedido.pedidoId(),
                        new Eventos.StockRechazado(pedido.pedidoId(), motivo + linea.sku()));
                return;
            }
            total = total.add(existencia.get().precio().multiply(BigDecimal.valueOf(linea.cantidad())));
        }
        for (Linea linea : lineas) {
            jdbc.sql("update producto set disponible = disponible - ? where sku = ?")
                    .params(linea.cantidad(), linea.sku()).update();
            jdbc.sql("insert into reserva (pedido_id, sku, cantidad) values (?, ?, ?)")
                    .params(pedido.pedidoId(), linea.sku(), linea.cantidad()).update();
        }
        outbox.publicar(Eventos.TEMA_INVENTARIO, pedido.pedidoId(),
                new Eventos.StockReservado(pedido.pedidoId(), pedido.tokenPago(), total));
    }

    @Transactional
    void confirmar(UUID pedidoId) {
        jdbc.sql("update reserva set estado = 'CONFIRMADA' where pedido_id = ? and estado = 'ACTIVA'")
                .param(pedidoId).update();
    }

    /** Compensación de la saga: el pago falló y el stock vuelve a estar a la venta. */
    @Transactional
    void liberar(UUID pedidoId) {
        jdbc.sql("""
                with liberada as (
                    update reserva set estado = 'LIBERADA'
                    where pedido_id = ? and estado = 'ACTIVA' returning sku, cantidad
                )
                update producto p set disponible = p.disponible + l.cantidad
                from liberada l where l.sku = p.sku
                """).param(pedidoId).update();
    }
}

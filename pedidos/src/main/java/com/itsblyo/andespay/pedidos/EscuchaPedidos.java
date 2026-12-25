package com.itsblyo.andespay.pedidos;

import com.itsblyo.andespay.mensajeria.Eventos;
import com.itsblyo.andespay.mensajeria.Eventos.PagoAprobado;
import com.itsblyo.andespay.mensajeria.Eventos.PagoRechazado;
import com.itsblyo.andespay.mensajeria.Eventos.StockRechazado;
import com.itsblyo.andespay.mensajeria.Eventos.StockReservado;
import com.itsblyo.andespay.mensajeria.Receptor;
import com.itsblyo.andespay.mensajeria.Sobre;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** El pedido avanza con lo que cuentan los demás servicios: nadie lo dirige desde el centro. */
@Component
class EscuchaPedidos {

    private final Receptor receptor;
    private final PedidoService servicio;

    EscuchaPedidos(Receptor receptor, PedidoService servicio) {
        this.receptor = receptor;
        this.servicio = servicio;
    }

    @KafkaListener(topics = {Eventos.TEMA_INVENTARIO, Eventos.TEMA_PAGOS})
    void alRecibir(String contenido) {
        receptor.recibir(contenido, this::aplicar);
    }

    private void aplicar(Sobre sobre) {
        switch (sobre.tipo()) {
            case "StockReservado" -> {
                var e = receptor.leer(sobre, StockReservado.class);
                servicio.avanzar(e.pedidoId(), EstadoPedido.RESERVADO, e.total(), null);
            }
            case "StockRechazado" -> {
                var e = receptor.leer(sobre, StockRechazado.class);
                servicio.avanzar(e.pedidoId(), EstadoPedido.RECHAZADO, null, e.motivo());
            }
            case "PagoAprobado" -> {
                var e = receptor.leer(sobre, PagoAprobado.class);
                servicio.avanzar(e.pedidoId(), EstadoPedido.PAGADO, e.monto(), null);
            }
            case "PagoRechazado" -> {
                var e = receptor.leer(sobre, PagoRechazado.class);
                servicio.avanzar(e.pedidoId(), EstadoPedido.CANCELADO, null, e.motivo());
            }
            default -> { /* Evento de otro interesado */ }
        }
    }
}

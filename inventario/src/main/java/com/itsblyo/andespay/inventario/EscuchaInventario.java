package com.itsblyo.andespay.inventario;

import com.itsblyo.andespay.mensajeria.Eventos;
import com.itsblyo.andespay.mensajeria.Eventos.PagoAprobado;
import com.itsblyo.andespay.mensajeria.Eventos.PagoRechazado;
import com.itsblyo.andespay.mensajeria.Eventos.PedidoCreado;
import com.itsblyo.andespay.mensajeria.Receptor;
import com.itsblyo.andespay.mensajeria.Sobre;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class EscuchaInventario {

    private final Receptor receptor;
    private final ReservaService reservas;

    EscuchaInventario(Receptor receptor, ReservaService reservas) {
        this.receptor = receptor;
        this.reservas = reservas;
    }

    @KafkaListener(topics = {Eventos.TEMA_PEDIDOS, Eventos.TEMA_PAGOS})
    void alRecibir(String contenido) {
        receptor.recibir(contenido, this::aplicar);
    }

    private void aplicar(Sobre sobre) {
        switch (sobre.tipo()) {
            case "PedidoCreado" -> reservas.reservar(receptor.leer(sobre, PedidoCreado.class));
            case "PagoAprobado" -> reservas.confirmar(receptor.leer(sobre, PagoAprobado.class).pedidoId());
            case "PagoRechazado" -> reservas.liberar(receptor.leer(sobre, PagoRechazado.class).pedidoId());
            default -> { /* Evento de otro interesado */ }
        }
    }
}

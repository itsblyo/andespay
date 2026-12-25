package com.itsblyo.andespay.pagos;

import com.itsblyo.andespay.mensajeria.Eventos;
import com.itsblyo.andespay.mensajeria.Receptor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class EscuchaPagos {

    private final Receptor receptor;
    private final PagoService pagos;

    EscuchaPagos(Receptor receptor, PagoService pagos) {
        this.receptor = receptor;
        this.pagos = pagos;
    }

    @KafkaListener(topics = Eventos.TEMA_INVENTARIO)
    void alRecibir(String contenido) {
        receptor.recibir(contenido, sobre -> {
            if ("StockReservado".equals(sobre.tipo())) {
                pagos.cobrar(receptor.leer(sobre, Eventos.StockReservado.class));
            }
        });
    }
}

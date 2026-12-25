package com.itsblyo.andespay.pedidos;

import com.itsblyo.andespay.mensajeria.Eventos;
import com.itsblyo.andespay.mensajeria.Outbox;
import com.itsblyo.andespay.pedidos.PedidoController.NuevoPedido;
import com.itsblyo.andespay.pedidos.PedidoController.PedidoVista;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class PedidoService {

    private final PedidoRepository pedidos;
    private final Outbox outbox;

    PedidoService(PedidoRepository pedidos, Outbox outbox) {
        this.pedidos = pedidos;
        this.outbox = outbox;
    }

    @Transactional
    PedidoVista crear(String clienteId, String clave, NuevoPedido datos) {
        var lineas = datos.lineas().stream().map(l -> new Pedido.Linea(l.sku(), l.cantidad())).toList();
        var pedido = pedidos.saveAndFlush(new Pedido(clienteId, clave, lineas));
        outbox.publicar(Eventos.TEMA_PEDIDOS, pedido.getId(),
                new Eventos.PedidoCreado(pedido.getId(), clienteId, datos.tokenPago(), datos.lineas().stream()
                        .map(l -> new Eventos.Linea(l.sku(), l.cantidad())).toList()));
        return PedidoVista.de(pedido);
    }

    @Transactional
    void avanzar(UUID id, EstadoPedido siguiente, BigDecimal total, String motivo) {
        var pedido = pedidos.findById(id).orElseThrow();
        if (pedido.cambiar(siguiente, total, motivo)) {
            outbox.publicar(Eventos.TEMA_PEDIDOS, id, new Eventos.PedidoActualizado(id, pedido.getClienteId(),
                    siguiente.name(), motivo));
        }
    }

    @Transactional(readOnly = true)
    Optional<PedidoVista> porClave(String clienteId, String clave) {
        return pedidos.findByClienteIdAndClaveIdempotencia(clienteId, clave).map(PedidoVista::de);
    }

    @Transactional(readOnly = true)
    Optional<PedidoVista> buscar(String clienteId, UUID id) {
        return pedidos.findByIdAndClienteId(id, clienteId).map(PedidoVista::de);
    }

    @Transactional(readOnly = true)
    Page<PedidoVista> listar(String clienteId, Pageable pagina) {
        return pedidos.findByClienteId(clienteId, pagina).map(PedidoVista::de);
    }
}

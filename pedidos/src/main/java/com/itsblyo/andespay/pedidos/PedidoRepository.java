package com.itsblyo.andespay.pedidos;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface PedidoRepository extends JpaRepository<Pedido, UUID> {

    Optional<Pedido> findByClienteIdAndClaveIdempotencia(String clienteId, String clave);

    Optional<Pedido> findByIdAndClienteId(UUID id, String clienteId);

    Page<Pedido> findByClienteId(String clienteId, Pageable pagina);
}

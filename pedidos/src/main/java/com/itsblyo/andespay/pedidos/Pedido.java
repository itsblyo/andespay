package com.itsblyo.andespay.pedidos;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;

@Entity
public class Pedido {

    @Id
    private UUID id;
    private String clienteId;
    private String claveIdempotencia;
    @Enumerated(EnumType.STRING)
    private EstadoPedido estado;
    private BigDecimal total;
    private String motivo;
    private Instant creadoEn;
    @Version
    private Long version;

    @ElementCollection
    @CollectionTable(name = "pedido_linea", joinColumns = @JoinColumn(name = "pedido_id"))
    @BatchSize(size = 50)
    private List<Linea> lineas = new ArrayList<>();

    @Embeddable
    public record Linea(@Column(nullable = false) String sku, int cantidad) {
    }

    protected Pedido() {
    }

    public Pedido(String clienteId, String claveIdempotencia, List<Linea> lineas) {
        this.id = UUID.randomUUID();
        this.clienteId = clienteId;
        this.claveIdempotencia = claveIdempotencia;
        this.estado = EstadoPedido.PENDIENTE;
        this.creadoEn = Instant.now();
        this.lineas.addAll(lineas);
    }

    /** Devuelve false si el cambio ya no corresponde al estado actual. */
    public boolean cambiar(EstadoPedido siguiente, BigDecimal nuevoTotal, String nuevoMotivo) {
        if (!estado.permite(siguiente)) {
            return false;
        }
        estado = siguiente;
        motivo = nuevoMotivo;
        if (nuevoTotal != null) {
            total = nuevoTotal;
        }
        return true;
    }

    public UUID getId() {
        return id;
    }

    public String getClienteId() {
        return clienteId;
    }

    public EstadoPedido getEstado() {
        return estado;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public String getMotivo() {
        return motivo;
    }

    public Instant getCreadoEn() {
        return creadoEn;
    }

    public List<Linea> getLineas() {
        return lineas;
    }
}

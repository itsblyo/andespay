package com.itsblyo.andespay.mensajeria;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Contratos que comparten los servicios. Cada record viaja dentro de un {@link Sobre}. */
public final class Eventos {

    public static final String TEMA_PEDIDOS = "andespay.pedidos";
    public static final String TEMA_INVENTARIO = "andespay.inventario";
    public static final String TEMA_PAGOS = "andespay.pagos";

    private Eventos() {
    }

    public record Linea(String sku, int cantidad) {
    }

    public record PedidoCreado(UUID pedidoId, String clienteId, String tokenPago, List<Linea> lineas) {
    }

    public record PedidoActualizado(UUID pedidoId, String clienteId, String estado, String motivo) {
    }

    public record StockReservado(UUID pedidoId, String tokenPago, BigDecimal total) {
    }

    public record StockRechazado(UUID pedidoId, String motivo) {
    }

    public record PagoAprobado(UUID pedidoId, UUID pagoId, BigDecimal monto) {
    }

    public record PagoRechazado(UUID pedidoId, String motivo) {
    }
}

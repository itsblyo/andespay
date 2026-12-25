package com.itsblyo.andespay.pedidos;

public enum EstadoPedido {
    PENDIENTE, RESERVADO, PAGADO, RECHAZADO, CANCELADO;

    /** Un pedido terminado no vuelve a cambiar, aunque llegue un evento atrasado. */
    public boolean permite(EstadoPedido siguiente) {
        return switch (this) {
            case PENDIENTE -> siguiente != PENDIENTE;
            case RESERVADO -> siguiente == PAGADO || siguiente == CANCELADO;
            case PAGADO, RECHAZADO, CANCELADO -> false;
        };
    }
}

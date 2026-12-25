package com.itsblyo.andespay.pagos;

import java.math.BigDecimal;
import java.util.UUID;

/** Puerto hacia el proveedor de pagos. La referencia le permite no cobrar dos veces. */
interface Pasarela {

    Resultado cobrar(UUID referencia, String token, BigDecimal monto);

    record Resultado(boolean aprobado, String motivo) {
    }
}

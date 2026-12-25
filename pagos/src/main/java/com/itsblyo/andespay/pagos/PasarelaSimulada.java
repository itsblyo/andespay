package com.itsblyo.andespay.pagos;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** No mueve dinero: aprueba solo el token de prueba "tok_aprobado". */
@Component
class PasarelaSimulada implements Pasarela {

    @Override
    public Resultado cobrar(UUID referencia, String token, BigDecimal monto) {
        return "tok_aprobado".equals(token)
                ? new Resultado(true, null)
                : new Resultado(false, "Fondos insuficientes");
    }
}

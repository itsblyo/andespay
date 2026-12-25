package com.itsblyo.andespay.inventario;

import static org.assertj.core.api.Assertions.assertThat;

import com.itsblyo.andespay.mensajeria.Eventos.Linea;
import com.itsblyo.andespay.mensajeria.Eventos.PedidoCreado;
import com.itsblyo.andespay.pruebas.Contenedores;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest(properties = "JWT_SECRETO=secreto-solo-para-pruebas-automaticas-1234")
@Import(Contenedores.class)
class ReservasTest {

    @Autowired
    ReservaService reservas;
    @Autowired
    JdbcClient jdbc;

    @BeforeEach
    void reiniciar() {
        jdbc.sql("delete from reserva").update();
        jdbc.sql("update producto set disponible = 3 where sku in ('TAZA-01', 'MIEL-500')").update();
    }

    @Test
    void veintePedidosALaVezNoVendenMasDeLoQueHay() throws Exception {
        var hilos = Executors.newFixedThreadPool(20);
        try {
            List<Callable<Void>> tareas = IntStream.range(0, 20).mapToObj(i -> (Callable<Void>) () -> {
                // La mitad pide los productos en orden inverso, para provocar bloqueos cruzados
                var a = new Linea("TAZA-01", 1);
                var b = new Linea("MIEL-500", 1);
                reservas.reservar(pedido(i % 2 == 0 ? List.of(a, b) : List.of(b, a)));
                return null;
            }).toList();
            for (var f : hilos.invokeAll(tareas)) {
                f.get();
            }
        } finally {
            hilos.shutdownNow();
        }

        assertThat(disponible("TAZA-01")).isZero();
        assertThat(disponible("MIEL-500")).isZero();
        assertThat(jdbc.sql("select count(distinct pedido_id) from reserva").query(Long.class).single()).isEqualTo(3);
    }

    @Test
    void siFaltaUnProductoNoSeReservaNinguno() {
        reservas.reservar(pedido(List.of(new Linea("MIEL-500", 1), new Linea("TAZA-01", 4))));

        assertThat(disponible("MIEL-500")).isEqualTo(3);
        assertThat(disponible("TAZA-01")).isEqualTo(3);
    }

    @Test
    void liberarDosVecesDevuelveElStockUnaSolaVez() {
        var pedido = pedido(List.of(new Linea("TAZA-01", 2)));
        reservas.reservar(pedido);
        assertThat(disponible("TAZA-01")).isEqualTo(1);

        reservas.liberar(pedido.pedidoId());
        reservas.liberar(pedido.pedidoId());

        assertThat(disponible("TAZA-01")).isEqualTo(3);
    }

    private static PedidoCreado pedido(List<Linea> lineas) {
        return new PedidoCreado(UUID.randomUUID(), "ana", "tok_aprobado", lineas);
    }

    private int disponible(String sku) {
        return jdbc.sql("select disponible from producto where sku = ?").param(sku).query(Integer.class).single();
    }
}

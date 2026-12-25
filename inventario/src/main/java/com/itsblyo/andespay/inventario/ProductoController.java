package com.itsblyo.andespay.inventario;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Tag(name = "Productos", description = "Catálogo y stock disponible")
@RestController
@RequestMapping("/api/productos")
class ProductoController {

    private final JdbcClient jdbc;

    ProductoController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    record Producto(String sku, String nombre, BigDecimal precio, int disponible) {
    }

    @Operation(summary = "Listar el catálogo")
    @GetMapping
    List<Producto> listar() {
        return jdbc.sql("select sku, nombre, precio, disponible from producto order by nombre")
                .query(Producto.class).list();
    }

    @Operation(summary = "Ver un producto")
    @GetMapping("/{sku}")
    Producto ver(@PathVariable String sku) {
        return jdbc.sql("select sku, nombre, precio, disponible from producto where sku = ?").param(sku)
                .query(Producto.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));
    }
}

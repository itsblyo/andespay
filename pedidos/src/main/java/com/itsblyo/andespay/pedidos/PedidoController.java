package com.itsblyo.andespay.pedidos;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.net.URI;
import java.security.Principal;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Tag(name = "Pedidos", description = "Crear un pedido y seguir su estado")
@RestController
@RequestMapping("/api/pedidos")
class PedidoController {

    private final PedidoService servicio;

    PedidoController(PedidoService servicio) {
        this.servicio = servicio;
    }

    record NuevoPedido(
            @NotEmpty @Size(max = 50) List<@Valid NuevaLinea> lineas,
            @Schema(example = "tok_aprobado", description = "Token de la pasarela simulada, nunca una tarjeta")
            @NotBlank @Size(max = 100) String tokenPago) {
    }

    record NuevaLinea(@Schema(example = "CAFE-250") @NotBlank @Size(max = 40) String sku,
                      @Schema(example = "2") @Positive @Max(1000) int cantidad) {
    }

    record PedidoVista(UUID id, EstadoPedido estado, BigDecimal total, String motivo, Instant creadoEn,
                       List<Pedido.Linea> lineas) {
        static PedidoVista de(Pedido p) {
            return new PedidoVista(p.getId(), p.getEstado(), p.getTotal(), p.getMotivo(), p.getCreadoEn(),
                    List.copyOf(p.getLineas()));
        }
    }

    @Operation(summary = "Crear un pedido",
            description = "Repetir la misma Idempotency-Key devuelve el pedido original, sin crear otro.")
    @PostMapping
    ResponseEntity<PedidoVista> crear(Principal cliente,
                                      @RequestHeader("Idempotency-Key") @NotBlank @Size(max = 80) String clave,
                                      @Valid @RequestBody NuevoPedido datos) {
        var skus = new HashSet<String>();
        if (!datos.lineas().stream().allMatch(l -> skus.add(l.sku()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Hay productos repetidos en el pedido");
        }
        var previo = servicio.porClave(cliente.getName(), clave);
        if (previo.isPresent()) {
            return ResponseEntity.ok(previo.get());
        }
        try {
            var pedido = servicio.crear(cliente.getName(), clave, datos);
            return ResponseEntity.accepted().location(URI.create("/api/pedidos/" + pedido.id())).body(pedido);
        } catch (DataIntegrityViolationException e) {
            // Dos peticiones iguales a la vez: ganó la otra
            return ResponseEntity.ok(servicio.porClave(cliente.getName(), clave).orElseThrow(() -> e));
        }
    }

    @Operation(summary = "Ver un pedido propio")
    @GetMapping("/{id}")
    PedidoVista ver(Principal cliente, @PathVariable UUID id) {
        return servicio.buscar(cliente.getName(), id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido no encontrado"));
    }

    @Operation(summary = "Listar los pedidos propios")
    @GetMapping
    PagedModel<PedidoVista> listar(Principal cliente, @RequestParam(defaultValue = "0") @Min(0) int pagina,
                                   @RequestParam(defaultValue = "20") @Min(1) @Max(100) int tamano) {
        return new PagedModel<>(servicio.listar(cliente.getName(),
                PageRequest.of(pagina, tamano, Sort.by("creadoEn").descending())));
    }
}

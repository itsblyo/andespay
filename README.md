# AndesPay

Pedidos y pagos en línea con microservicios. Cada servicio tiene su propia base, y se coordinan con eventos de Kafka.

> Proyecto personal. La empresa, los datos y los usuarios son ficticios.

![Monitoreo](docs/monitoreo.png)

## Arquitectura

```mermaid
flowchart LR
  C[Cliente] --> G[Gateway<br/>JWT y límite de peticiones]
  G --> P[Pedidos] & I[Inventario] & N[Notificaciones]
  P -- PedidoCreado --> K{{Kafka}}
  K --> I & PG[Pagos] & N
  I -- StockReservado --> K
  PG -- PagoAprobado / PagoRechazado --> K
  K --> P
  G -.-> R[(Redis)]
```

1. **Pedidos** guarda el pedido y anuncia `PedidoCreado`.
2. **Inventario** reserva todo el stock o nada, y calcula el total.
3. **Pagos** cobra con una pasarela simulada.
4. Si el pago falla, **Inventario** devuelve el stock y **Pedidos** cancela.

## Decisiones

- **Saga por coreografía.** No hay una transacción entre servicios: cada paso tiene su compensación.
- **Outbox.** El evento se guarda en la misma transacción que el cambio, y un proceso lo lleva a Kafka. Si Kafka cae, no se pierde nada.
- **Consumo único.** Kafka puede entregar dos veces. Cada servicio registra los eventos que ya procesó.
- **Idempotency-Key.** Repetir una petición devuelve el mismo pedido, sin cobrar otra vez.
- **Sin sobreventa.** Las filas se bloquean siempre en el mismo orden, para evitar bloqueos cruzados.
- **Cola de errores.** Un mensaje ilegible se aparta y no detiene a los demás.

## Cómo correrlo

Necesitas Docker y, para la demo, Node 18 o superior.

```bash
cp .env.example .env   # y cambia los valores
docker compose up -d --build --wait
node scripts/demo.mjs
```

API en http://localhost:9080, Swagger en http://localhost:9081/swagger-ui.html y Grafana en http://localhost:9030 (usuario `admin`).

## Pruebas

```bash
mvn verify            # usa Testcontainers: solo necesita Java 17, Maven y Docker
node scripts/demo.mjs # recorre el sistema ya levantado
```

Entre otras cosas, se prueba que 20 pedidos simultáneos no vendan más de lo que hay y que un evento repetido no cobre dos veces.

## Límites conocidos

- Los usuarios son de demostración. En producción usaría un proveedor de identidad.
- Kafka corre con un solo nodo, sin réplicas.
- La pasarela es simulada: aprueba solo el token `tok_aprobado`.

**Stack:** Java 17, Spring Boot 3.5, Spring Cloud Gateway, Kafka, PostgreSQL, Redis, Flyway, Prometheus, Grafana, Docker.

create table pedido (
    id                  uuid primary key,
    cliente_id          text           not null,
    clave_idempotencia  text           not null,
    estado              text           not null check (estado in ('PENDIENTE', 'RESERVADO', 'PAGADO', 'RECHAZADO', 'CANCELADO')),
    total               numeric(12, 2),
    motivo              text,
    creado_en           timestamptz    not null,
    version             bigint         not null,
    unique (cliente_id, clave_idempotencia)
);
create index pedido_cliente on pedido (cliente_id, creado_en desc);

create table pedido_linea (
    pedido_id uuid not null references pedido (id),
    sku       text not null,
    cantidad  int  not null check (cantidad > 0),
    primary key (pedido_id, sku)
);

create table pago (
    id        uuid primary key,
    pedido_id uuid           not null unique, -- un pedido se cobra una sola vez
    monto     numeric(12, 2) not null check (monto > 0),
    estado    text           not null check (estado in ('APROBADO', 'RECHAZADO')),
    motivo    text,
    creado_en timestamptz    not null default now()
);

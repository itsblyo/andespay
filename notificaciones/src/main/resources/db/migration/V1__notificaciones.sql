create table notificacion (
    id         bigint generated always as identity primary key,
    cliente_id text        not null,
    pedido_id  uuid        not null,
    texto      text        not null,
    creada_en  timestamptz not null default now()
);
create index notificacion_cliente on notificacion (cliente_id, id desc);

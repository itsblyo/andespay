create table outbox (
    secuencia  bigint generated always as identity primary key,
    id         uuid        not null unique,
    tema       text        not null,
    clave      text        not null,
    contenido  text        not null,
    creado_en  timestamptz not null default now(),
    enviado_en timestamptz
);
create index outbox_pendiente on outbox (secuencia) where enviado_en is null;

create table evento_procesado (
    id           uuid primary key,
    procesado_en timestamptz not null default now()
);

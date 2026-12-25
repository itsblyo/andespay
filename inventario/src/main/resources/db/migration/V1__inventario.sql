create table producto (
    sku        text primary key,
    nombre     text           not null,
    precio     numeric(12, 2) not null check (precio > 0),
    disponible int            not null check (disponible >= 0)
);

create table reserva (
    pedido_id uuid not null,
    sku       text not null references producto (sku),
    cantidad  int  not null check (cantidad > 0),
    estado    text not null default 'ACTIVA' check (estado in ('ACTIVA', 'CONFIRMADA', 'LIBERADA')),
    primary key (pedido_id, sku)
);

-- Catálogo de una tienda ficticia
insert into producto (sku, nombre, precio, disponible) values
    ('CAFE-250', 'Café de altura 250 g', 28.90, 120),
    ('CACAO-100', 'Chocolate 70 % 100 g', 16.50, 80),
    ('MIEL-500', 'Miel de abeja 500 g', 24.00, 45),
    ('QUINUA-1K', 'Quinua blanca 1 kg', 15.80, 200),
    ('TAZA-01', 'Taza de cerámica', 39.90, 3);

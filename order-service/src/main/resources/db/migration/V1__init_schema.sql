Create table events (
    id UUID PRIMARY KEY,
    title varchar(255) not NULL,
    city varchar(255) not NULL,
    venue varchar(255) not null,
    starts_at timestamp not null,
    sale_starts_at timestamp not null,
    status varchar(32) not null,
    created_at timestamp not null

);

create table ticket_pools (
    id UUID primary key,
    event_id UUID not null references events(id),
    name varchar(255) not null,
    price numeric(12,2) not null,
    currency varchar(3) not null,
    total_capacity integer not null,
    available_capacity integer not null,
    reserved_capacity integer not null,
    sold_capacity integer not null,
    created_at timestamp not null
);

create table reservations (
    id UUID primary key,
    event_id UUID not null references events(id),
    ticket_pool_id UUID not null references ticket_pools(id),
    user_id UUID not null,
    status varchar(32) not null,
    expires_at TIMESTAMP not null,
    created_at timestamp not null,
    confirmed_at timestamp,
    cancelled_at timestamp
);

create table orders (
    id UUID primary key,
    user_id UUID not null,
    event_id UUID not null references events(id),
    ticket_pool_id UUID not null references ticket_pools(id),
    reservation_id UUID not null references reservations(id),
    status varchar(32) not null,
    amount numeric(12,2) not null,
    currency varchar(3) not null,
    created_at timestamp not null,
    updated_at timestamp not null
);
Alter table orders
add column idempotency_key UUID;

create unique index ux_orders_user_id_idempotency_key
on orders(user_id,idempotency_key)
where idempotency_key is not null;
CREATE TABLE ticket_deliveries
(
    id           UUID PRIMARY KEY,
    order_id     UUID         NOT NULL,
    user_id      UUID         NOT NULL,
    event_id     UUID         NOT NULL,
    status       VARCHAR(32)  NOT NULL,
    created_at   TIMESTAMP    NOT NULL,
    processed_at TIMESTAMP
);

CREATE UNIQUE INDEX ux_ticket_deliveries_order_id
    ON ticket_deliveries (order_id);
Create table outbox_events (
    id UUID PRIMARY KEY ,
    aggregate_type varchar(64) not NULL,
    aggregate_id UUID not null,
    event_type varchar(128) not null,
    payload text not null,
    status varchar(32) not null ,
    created_at timestamp not null,
    published_at timestamp
);

create index ix_outbox_events_status_created_at on outbox_events(status,created_at);
alter table outbox_events
add column attempt_count integer not null default 0,
add column next_attempt_at timestamp,
add column last_error text;

alter table outbox_events
add constraint chk_outbox_attempt_count
check (attempt_count >= 0);

create index ix_outbox_events_retry
on outbox_events(status,next_attempt_at,created_at);
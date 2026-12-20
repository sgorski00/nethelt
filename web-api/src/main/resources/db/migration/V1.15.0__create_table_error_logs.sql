CREATE TABLE error_logs (
    id bigserial PRIMARY KEY,
    occurred_at TIMESTAMPTZ NOT NULL,
    logger varchar(255) NOT NULL,
    message text NOT NULL,
    stack_trace text,
    request_method varchar(16),
    request_path varchar(2048)
);

CREATE INDEX idx_error_logs_occurred_at ON error_logs (occurred_at);

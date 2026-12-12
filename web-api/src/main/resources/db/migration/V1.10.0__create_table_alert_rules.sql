CREATE TABLE alert_rules (
    id bigserial PRIMARY KEY,
    task_id bigint NOT NULL REFERENCES monitoring_tasks(id) ON DELETE CASCADE,
    condition_type varchar(32) NOT NULL,
    count integer,
    threshold double precision,
    minutes integer,
    is_enabled boolean NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_alert_rules_task_id ON alert_rules(task_id);

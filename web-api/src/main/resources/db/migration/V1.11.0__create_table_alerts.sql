ALTER TABLE alert_rules ADD COLUMN state varchar(16) NOT NULL DEFAULT 'OK';

CREATE TABLE alerts (
    id bigserial PRIMARY KEY,
    rule_id bigint NOT NULL REFERENCES alert_rules(id) ON DELETE CASCADE,
    fired_at TIMESTAMPTZ NOT NULL,
    resolved_at TIMESTAMPTZ,
    value double precision
);

CREATE INDEX idx_alerts_rule_id ON alerts(rule_id);

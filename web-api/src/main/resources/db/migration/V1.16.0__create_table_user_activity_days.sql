CREATE TABLE user_activity_days (
    id bigserial PRIMARY KEY,
    user_id bigint NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    activity_date date NOT NULL,
    UNIQUE (user_id, activity_date)
);

CREATE INDEX idx_user_activity_days_activity_date ON user_activity_days (activity_date);

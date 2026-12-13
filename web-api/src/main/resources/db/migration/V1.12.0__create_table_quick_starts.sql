CREATE TABLE quick_starts (
    user_id bigint PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    hidden boolean NOT NULL DEFAULT false
);

CREATE TABLE quick_start_completed_steps (
    user_id bigint NOT NULL REFERENCES quick_starts(user_id) ON DELETE CASCADE,
    step varchar(32) NOT NULL,
    CONSTRAINT pk_quick_start_completed_steps PRIMARY KEY (user_id, step)
);

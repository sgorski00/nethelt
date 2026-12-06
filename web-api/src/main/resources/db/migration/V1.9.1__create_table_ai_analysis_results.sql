CREATE TABLE ai_analysis_results (
    id bigserial PRIMARY KEY,
    task_id bigint NOT NULL REFERENCES monitoring_tasks(id) ON DELETE CASCADE,
    window_start TIMESTAMPTZ NOT NULL,
    score double precision,
    anomaly boolean NOT NULL,
    baseline_status varchar(16) NOT NULL,
    model_version varchar(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_ai_analysis_results_task_id_window_start UNIQUE (task_id, window_start),
    CHECK (score BETWEEN 0 AND 1)
);

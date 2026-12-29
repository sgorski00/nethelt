-- The metrics queries read only these columns, so they can use the index without reading the table
ALTER TABLE monitoring_results DROP CONSTRAINT uq_monitoring_results_task_id_executed_at;

ALTER TABLE monitoring_results ADD CONSTRAINT uq_monitoring_results_task_id_executed_at
    UNIQUE (task_id, executed_at) INCLUDE (success, response_time_ms);

ALTER TABLE monitoring_tasks ADD COLUMN ai_analysis_enabled boolean NOT NULL DEFAULT false;
ALTER TABLE monitoring_tasks ADD COLUMN ai_sensitivity varchar(16) NOT NULL DEFAULT 'MEDIUM';

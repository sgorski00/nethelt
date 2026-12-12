UPDATE alert_rules SET count = NULL WHERE condition_type = 'AI_ANOMALY';

DELETE FROM alert_rules duplicate
USING alert_rules kept
WHERE duplicate.condition_type = 'AI_ANOMALY'
  AND kept.condition_type = 'AI_ANOMALY'
  AND duplicate.task_id = kept.task_id
  AND duplicate.id > kept.id;

INSERT INTO alert_rules (task_id, condition_type, is_enabled, state)
SELECT t.id, 'AI_ANOMALY', true, 'OK'
FROM monitoring_tasks t
WHERE t.ai_analysis_enabled
  AND NOT EXISTS (
      SELECT 1 FROM alert_rules r WHERE r.task_id = t.id AND r.condition_type = 'AI_ANOMALY'
  );

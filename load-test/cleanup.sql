-- Removes everything created by seed.sql and by the test itself. Other accounts are not touched.
\set ON_ERROR_STOP on

BEGIN;

CREATE TEMP TABLE seed_users ON COMMIT DROP AS
SELECT id FROM users WHERE email LIKE 'load-test-%@example.invalid';

CREATE TEMP TABLE seed_tasks ON COMMIT DROP AS
SELECT t.id, t.configuration_id
FROM monitoring_tasks t
JOIN devices d ON d.id = t.device_id
JOIN networks n ON n.id = d.network_id
JOIN seed_users u ON u.id = n.user_id;

CREATE TEMP TABLE seed_extensions ON COMMIT DROP AS
SELECT r.monitoring_result_extension_id AS id
FROM monitoring_results r JOIN seed_tasks t ON t.id = r.task_id;

-- Without triggers and cascades, which take minutes here, so all three tables are deleted explicitly
SET LOCAL session_replication_role = replica;

DELETE FROM monitoring_results r USING seed_tasks t WHERE r.task_id = t.id;
DELETE FROM ping_result_extensions p USING seed_extensions e WHERE p.id = e.id;
DELETE FROM monitoring_result_extensions m USING seed_extensions e WHERE m.id = e.id;

SET LOCAL session_replication_role = origin;

DELETE FROM monitoring_task_configurations c USING seed_tasks t WHERE c.id = t.configuration_id;
DELETE FROM networks WHERE user_id IN (SELECT id FROM seed_users);
DELETE FROM refresh_tokens WHERE user_id IN (SELECT id FROM seed_users);
DELETE FROM users WHERE id IN (SELECT id FROM seed_users);

COMMIT;

VACUUM ANALYZE;

SELECT count(*) AS load_test_users_left FROM users WHERE email LIKE 'load-test-%@example.invalid';

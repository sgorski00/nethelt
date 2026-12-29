-- Test data: 100 accounts, each with one network, 10 devices with a PING task every 60 s
-- and the last 26 hours of results. Usage: psql -v password=... -f seed.sql
-- Accounts are inserted directly, so no welcome emails are sent.
\set ON_ERROR_STOP on

BEGIN;

CREATE EXTENSION pgcrypto;

INSERT INTO users (email, password_hash, role)
SELECT 'load-test-' || n || '@example.invalid', crypt(:'password', gen_salt('bf', 10)), 'USER'
FROM generate_series(1, 100) n;

CREATE TEMP TABLE seed_users ON COMMIT DROP AS
SELECT id FROM users WHERE email LIKE 'load-test-%@example.invalid';

INSERT INTO notification_preferences (user_id) SELECT id FROM seed_users;

INSERT INTO networks (user_id, name) SELECT id, 'Load test' FROM seed_users;

INSERT INTO devices (network_id, name, ip_address, ip_numeric, type)
SELECT n.id, 'Device ' || i, '192.168.1.0'::inet + i, ('192.168.1.0'::inet + i) - '0.0.0.0'::inet, 'NETWORK_DEVICE'
FROM networks n JOIN seed_users u ON u.id = n.user_id CROSS JOIN generate_series(1, 10) i;

CREATE TEMP TABLE seed_tasks ON COMMIT DROP AS
SELECT d.id AS device_id, nextval('monitoring_task_configurations_id_seq') AS configuration_id
FROM devices d JOIN networks n ON n.id = d.network_id JOIN seed_users u ON u.id = n.user_id;

INSERT INTO monitoring_task_configurations (id) SELECT configuration_id FROM seed_tasks;
INSERT INTO ping_task_configurations (id, timeout)
SELECT configuration_id, interval '1 second' FROM seed_tasks;
INSERT INTO monitoring_tasks (device_id, type, interval, configuration_id)
SELECT device_id, 'PING', interval '60 seconds', configuration_id FROM seed_tasks;

CREATE TEMP TABLE seed_results ON COMMIT DROP AS
SELECT nextval('monitoring_result_extensions_id_seq') AS extension_id,
       t.id AS task_id,
       date_trunc('minute', now()) - minute * interval '1 minute' AS executed_at,
       random() < 0.99 AS success
FROM monitoring_tasks t
JOIN seed_tasks s ON s.configuration_id = t.configuration_id
CROSS JOIN generate_series(26 * 60, 1, -1) minute;

-- Foreign keys of these rows are correct by construction, checking 4.7 million of them takes minutes
SET LOCAL session_replication_role = replica;

INSERT INTO monitoring_result_extensions (id) SELECT extension_id FROM seed_results;
INSERT INTO ping_result_extensions (id) SELECT extension_id FROM seed_results;
INSERT INTO monitoring_results (task_id, executed_at, success, response_time_ms, monitoring_result_extension_id)
SELECT task_id, executed_at, success, CASE WHEN success THEN (2 + random() * 30)::bigint END, extension_id
FROM seed_results ORDER BY executed_at;

SET LOCAL session_replication_role = origin;

DROP EXTENSION pgcrypto;

COMMIT;

VACUUM ANALYZE;

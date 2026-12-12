UPDATE monitoring_results r
SET success = false
FROM telnet_result_extensions t
WHERE t.id = r.monitoring_result_extension_id
  AND t.port_open = false
  AND r.success = true;

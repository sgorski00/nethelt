package pl.sgorski.nethelt.webapi.features.alert_rule.repository;

import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.Alert;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRule;

public interface AlertRepository extends JpaRepository<Alert, Long> {
  Optional<Alert> findFirstByRuleAndResolvedAtIsNullOrderByFiredAtDesc(AlertRule rule);

  String NETWORK_SCOPE =
      """
      WHERE d.network.id = :networkId
        AND (:deviceId IS NULL OR d.id = :deviceId)
        AND (:taskId IS NULL OR t.id = :taskId)
        AND (:active = false OR a.resolvedAt IS NULL)
      """;

  @Query(
      value =
          """
          SELECT a FROM Alert a
          JOIN FETCH a.rule r
          JOIN FETCH r.task t
          JOIN FETCH t.device d
          """
              + NETWORK_SCOPE
              + "ORDER BY a.firedAt DESC, a.id DESC",
      countQuery =
          """
          SELECT COUNT(a) FROM Alert a
          JOIN a.rule r
          JOIN r.task t
          JOIN t.device d
          """
              + NETWORK_SCOPE)
  Page<Alert> findAllInNetwork(
      @Param("networkId") Long networkId,
      @Param("deviceId") @Nullable Long deviceId,
      @Param("taskId") @Nullable Long taskId,
      @Param("active") boolean active,
      Pageable pageable);

  @Query(
      """
      SELECT a FROM Alert a
      JOIN FETCH a.rule r
      JOIN FETCH r.task t
      JOIN FETCH t.device d
      WHERE d.network.id = :networkId AND a.resolvedAt IS NULL
      ORDER BY a.firedAt DESC, a.id DESC
      """)
  List<Alert> findActiveInNetwork(@Param("networkId") Long networkId);
}

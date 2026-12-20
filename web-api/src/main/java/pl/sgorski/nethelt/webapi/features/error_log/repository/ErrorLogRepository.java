package pl.sgorski.nethelt.webapi.features.error_log.repository;

import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.sgorski.nethelt.webapi.features.error_log.domain.ErrorLog;

public interface ErrorLogRepository
    extends JpaRepository<ErrorLog, Long>, JpaSpecificationExecutor<ErrorLog> {

  @Modifying
  @Query("DELETE FROM ErrorLog e WHERE e.occurredAt < :before")
  int deleteOccurredBefore(@Param("before") Instant before);
}

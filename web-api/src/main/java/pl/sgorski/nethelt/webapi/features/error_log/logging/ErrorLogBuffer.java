package pl.sgorski.nethelt.webapi.features.error_log.logging;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;
import pl.sgorski.nethelt.webapi.features.error_log.config.ErrorLogProperties;
import pl.sgorski.nethelt.webapi.features.error_log.domain.ErrorLog;

/**
 * Keeps captured error logs in memory until they are saved, so logging never waits for the
 * database. When the buffer is full new entries are dropped and counted.
 */
@Component
public class ErrorLogBuffer {

  private static final ThreadLocal<Boolean> CAPTURE_SUPPRESSED =
      ThreadLocal.withInitial(() -> false);

  private final BlockingQueue<ErrorLog> queue;
  private final AtomicLong droppedCount = new AtomicLong();

  public ErrorLogBuffer(ErrorLogProperties properties) {
    this.queue = new ArrayBlockingQueue<>(properties.bufferSize());
  }

  public void add(ErrorLog errorLog) {
    if (CAPTURE_SUPPRESSED.get()) {
      return;
    }
    if (!queue.offer(errorLog)) {
      droppedCount.incrementAndGet();
    }
  }

  public List<ErrorLog> drain() {
    var errorLogs = new ArrayList<ErrorLog>(queue.size());
    queue.drainTo(errorLogs);
    return errorLogs;
  }

  public long takeDroppedCount() {
    return droppedCount.getAndSet(0);
  }

  /** Errors logged while saving the buffer (e.g. by Hibernate) must not be captured again. */
  public void runWithoutCapture(Runnable action) {
    CAPTURE_SUPPRESSED.set(true);
    try {
      action.run();
    } finally {
      CAPTURE_SUPPRESSED.remove();
    }
  }
}

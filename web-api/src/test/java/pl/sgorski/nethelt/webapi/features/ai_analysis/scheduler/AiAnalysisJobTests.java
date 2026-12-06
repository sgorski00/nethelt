package pl.sgorski.nethelt.webapi.features.ai_analysis.scheduler;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.sgorski.nethelt.webapi.features.ai_analysis.service.AiAnalysisService;

@ExtendWith(MockitoExtension.class)
public class AiAnalysisJobTests {

  @Mock private AiAnalysisService aiAnalysisService;
  @InjectMocks private AiAnalysisJob aiAnalysisJob;

  @Test
  void analyse_shouldRunAnalysis() {
    aiAnalysisJob.analyse();

    verify(aiAnalysisService).analyse(any());
  }

  @Test
  void analyse_shouldNotThrow_whenAnalysisFails() {
    doThrow(new RuntimeException("DB down")).when(aiAnalysisService).analyse(any());

    assertDoesNotThrow(() -> aiAnalysisJob.analyse());
  }

  @Test
  void analyse_shouldSkipRun_whenPreviousIsStillRunning() throws InterruptedException {
    var started = new CountDownLatch(1);
    var release = new CountDownLatch(1);
    doAnswer(
            _ -> {
              started.countDown();
              release.await(5, TimeUnit.SECONDS);
              return null;
            })
        .when(aiAnalysisService)
        .analyse(any());
    var slowRun = Thread.ofVirtual().start(aiAnalysisJob::analyse);
    assertTrue(started.await(5, TimeUnit.SECONDS));

    aiAnalysisJob.analyse();
    release.countDown();
    slowRun.join();

    verify(aiAnalysisService, times(1)).analyse(any());
  }

  @Test
  void analyse_shouldRunAgain_afterPreviousRunFailed() {
    doThrow(new RuntimeException("DB down")).doNothing().when(aiAnalysisService).analyse(any());

    aiAnalysisJob.analyse();
    aiAnalysisJob.analyse();

    verify(aiAnalysisService, times(2)).analyse(any());
  }
}

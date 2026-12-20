package pl.sgorski.nethelt.webapi.features.ai_analysis.scheduler;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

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
  void run_shouldRunAnalysis() {
    aiAnalysisJob.run();

    verify(aiAnalysisService).analyse(any());
  }

  @Test
  void run_shouldNotThrow_whenAnalysisFails() {
    doThrow(new RuntimeException("DB down")).when(aiAnalysisService).analyse(any());

    assertDoesNotThrow(() -> aiAnalysisJob.run());
  }
}

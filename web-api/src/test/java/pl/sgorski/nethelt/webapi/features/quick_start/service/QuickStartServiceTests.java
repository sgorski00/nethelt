package pl.sgorski.nethelt.webapi.features.quick_start.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.sgorski.nethelt.webapi.features.quick_start.domain.QuickStart;
import pl.sgorski.nethelt.webapi.features.quick_start.domain.QuickStartStep;
import pl.sgorski.nethelt.webapi.features.quick_start.repository.QuickStartRepository;

@ExtendWith(MockitoExtension.class)
public class QuickStartServiceTests {

  @Mock private QuickStartRepository repository;
  @InjectMocks private QuickStartService service;

  @Test
  void getQuickStart_shouldReturnSavedQuickStart_whenExists() {
    var saved = new QuickStart(1L);
    when(repository.findById(1L)).thenReturn(Optional.of(saved));

    assertSame(saved, service.getQuickStart(1L));
  }

  @Test
  void getQuickStart_shouldReturnEmptyVisibleQuickStart_whenNotSaved() {
    when(repository.findById(1L)).thenReturn(Optional.empty());

    var quickStart = service.getQuickStart(1L);

    assertEquals(1L, quickStart.getUserId());
    assertFalse(quickStart.isHidden());
    assertTrue(quickStart.getCompletedSteps().isEmpty());
  }

  @Test
  void setHidden_shouldSaveHiddenFlag() {
    when(repository.findById(1L)).thenReturn(Optional.empty());
    when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

    var quickStart = service.setHidden(1L, true);

    assertTrue(quickStart.isHidden());
  }

  @Test
  void completeSteps_shouldAddStepsToSavedOnes() {
    var saved = new QuickStart(1L);
    saved.completeSteps(Set.of(QuickStartStep.ADD_DEVICE));
    when(repository.findById(1L)).thenReturn(Optional.of(saved));
    when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

    var quickStart =
        service.completeSteps(1L, Set.of(QuickStartStep.ADD_DEVICE, QuickStartStep.OPEN_DASHBOARD));

    assertEquals(
        Set.of(QuickStartStep.ADD_DEVICE, QuickStartStep.OPEN_DASHBOARD),
        quickStart.getCompletedSteps());
  }
}

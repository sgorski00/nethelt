package pl.sgorski.nethelt.webapi.features.alert_rule.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.Alert;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertCheck;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertConditionType;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRule;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRuleParameters;
import pl.sgorski.nethelt.webapi.features.alert_rule.domain.AlertRuleState;
import pl.sgorski.nethelt.webapi.features.alert_rule.dto.event.AlertFiredEvent;
import pl.sgorski.nethelt.webapi.features.alert_rule.dto.event.AlertResolvedEvent;
import pl.sgorski.nethelt.webapi.features.alert_rule.repository.AlertRepository;
import pl.sgorski.nethelt.webapi.features.alert_rule.repository.AlertRuleRepository;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.TaskType;
import pl.sgorski.nethelt.webapi.utils.TestDeviceFactory;
import pl.sgorski.nethelt.webapi.utils.TestMonitoringTaskFactory;

@ExtendWith(MockitoExtension.class)
public class AlertEvaluationServiceTests {

  private static final Instant NOW = Instant.parse("2026-12-12T10:00:00Z");

  @Mock private AlertRuleRepository alertRuleRepository;
  @Mock private AlertRepository alertRepository;
  @Mock private AlertConditionChecker alertConditionChecker;
  @Mock private ApplicationEventPublisher eventPublisher;
  @InjectMocks private AlertEvaluationService alertEvaluationService;

  private AlertRule rule;

  @BeforeEach
  void setUp() {
    var device = TestDeviceFactory.createDevice("Router", "10.0.0.1");
    var task = TestMonitoringTaskFactory.createTask(device, TaskType.PING, Duration.ofSeconds(5));
    rule =
        new AlertRule(
            task, AlertConditionType.CONSECUTIVE_FAILURES, new AlertRuleParameters(3, null, null));
    when(alertRuleRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(rule));
  }

  @Test
  void evaluate_shouldFireAndNotify_whenConditionBreached() {
    when(alertConditionChecker.check(rule, NOW)).thenReturn(new AlertCheck(true, 3.0));

    alertEvaluationService.evaluate(1L, NOW);

    assertEquals(AlertRuleState.FIRING, rule.getState());
    verify(alertRepository).save(argThat((Alert alert) -> alert.getFiredAt().equals(NOW)));
    verify(eventPublisher).publishEvent(any(AlertFiredEvent.class));
  }

  @Test
  void evaluate_shouldNotNotifyAgain_whenAlreadyFiring() {
    rule.fire();
    when(alertConditionChecker.check(rule, NOW)).thenReturn(new AlertCheck(true, 5.0));

    alertEvaluationService.evaluate(1L, NOW);

    verifyNoInteractions(alertRepository, eventPublisher);
  }

  @Test
  void evaluate_shouldResolveAndNotify_whenConditionNoLongerBreached() {
    rule.fire();
    var alert = new Alert(rule, NOW.minusSeconds(600), 3.0);
    when(alertConditionChecker.check(rule, NOW)).thenReturn(new AlertCheck(false, 0.0));
    when(alertRepository.findFirstByRuleAndResolvedAtIsNullOrderByFiredAtDesc(rule))
        .thenReturn(Optional.of(alert));

    alertEvaluationService.evaluate(1L, NOW);

    assertEquals(AlertRuleState.OK, rule.getState());
    assertEquals(NOW, alert.getResolvedAt());
    verify(eventPublisher).publishEvent(any(AlertResolvedEvent.class));
  }

  @Test
  void evaluate_shouldDoNothing_whenOkAndNotBreached() {
    when(alertConditionChecker.check(rule, NOW)).thenReturn(new AlertCheck(false, 0.0));

    alertEvaluationService.evaluate(1L, NOW);

    verifyNoInteractions(alertRepository, eventPublisher);
  }

  @Test
  void evaluate_shouldResolveWithoutNotification_whenRuleDisabled() {
    rule.fire();
    rule.disable();
    var alert = new Alert(rule, NOW.minusSeconds(600), 3.0);
    when(alertRepository.findFirstByRuleAndResolvedAtIsNullOrderByFiredAtDesc(rule))
        .thenReturn(Optional.of(alert));

    alertEvaluationService.evaluate(1L, NOW);

    assertEquals(AlertRuleState.OK, rule.getState());
    assertEquals(NOW, alert.getResolvedAt());
    verifyNoInteractions(alertConditionChecker, eventPublisher);
  }
}

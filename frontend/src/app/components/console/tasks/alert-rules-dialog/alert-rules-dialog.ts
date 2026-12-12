import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { DIALOG_DATA, DialogRef } from '@angular/cdk/dialog';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { switchMap } from 'rxjs';
import { AlertsService } from '../../../../services/alerts-service';
import { MonitoringTaskResponse } from '../../../../models/tasks/monitoring-task-response';
import { TaskType } from '../../../../models/tasks/task-type';
import {
  ALERT_CONDITION_LABELS,
  ALERT_CONDITION_PARAMETERS,
  ALERT_RULE_PRESETS,
  AlertConditionType,
  AlertRulePreset,
  conditionTypesFor,
  describeCondition,
} from '../../../../models/alerts/alert-condition-type';
import { AlertRuleResponse, AlertRuleState } from '../../../../models/alerts/alert-rule-response';
import { AlertRuleRequest } from '../../../../models/alerts/alert-rule-request';

interface AlertRulesDialogData {
  deviceId: number;
  task: MonitoringTaskResponse & { type: TaskType };
}

@Component({
  selector: 'app-alert-rules-dialog',
  imports: [ReactiveFormsModule],
  templateUrl: './alert-rules-dialog.html',
  styleUrl: './alert-rules-dialog.scss',
})
export class AlertRulesDialog {
  private readonly fb = inject(FormBuilder);
  private readonly dialogRef = inject(DialogRef);
  private readonly alertsService = inject(AlertsService);

  protected readonly data = inject<AlertRulesDialogData>(DIALOG_DATA);

  protected readonly ALERT_CONDITION_LABELS = ALERT_CONDITION_LABELS;
  protected readonly AlertRuleState = AlertRuleState;
  protected readonly AlertConditionType = AlertConditionType;
  protected readonly COLLAPSE_ABOVE = 3;
  protected readonly describeCondition = describeCondition;
  protected readonly conditionTypes = conditionTypesFor(this.data.task);
  protected readonly presets = ALERT_RULE_PRESETS.filter((preset) =>
    this.conditionTypes.includes(preset.conditionType),
  );

  private readonly reload = signal(0);
  protected readonly rules = toSignal(
    toObservable(this.reload).pipe(
      switchMap(() => this.alertsService.getRules(this.data.deviceId, this.data.task.id)),
    ),
    { initialValue: [] },
  );
  protected readonly firingCount = computed(
    () =>
      this.rules().filter((rule) => rule.isEnabled && rule.state === AlertRuleState.FIRING).length,
  );
  protected readonly editedRuleId = signal<number | null>(null);
  protected readonly errorMessage = signal('');

  protected readonly ruleForm = this.fb.group({
    conditionType: this.fb.nonNullable.control(AlertConditionType.NO_SUCCESS_FOR),
    count: this.fb.control<number | null>(null),
    threshold: this.fb.control<number | null>(null),
    minutes: this.fb.control<number | null>(5),
  });
  private readonly conditionType = toSignal(this.ruleForm.controls.conditionType.valueChanges, {
    initialValue: this.ruleForm.controls.conditionType.value,
  });
  protected readonly parameters = computed(() => ALERT_CONDITION_PARAMETERS[this.conditionType()]);

  protected applyPreset(preset: AlertRulePreset): void {
    this.ruleForm.setValue({
      conditionType: preset.conditionType,
      count: preset.count ?? null,
      threshold: preset.threshold ?? null,
      minutes: preset.minutes ?? null,
    });
  }

  protected edit(rule: AlertRuleResponse): void {
    this.editedRuleId.set(rule.id);
    this.ruleForm.setValue({
      conditionType: rule.conditionType,
      count: rule.count,
      threshold: rule.threshold,
      minutes: rule.minutes,
    });
  }

  protected cancelEdit(): void {
    this.editedRuleId.set(null);
    this.ruleForm.reset();
  }

  protected submit(): void {
    const value = this.ruleForm.getRawValue();
    const parameters = ALERT_CONDITION_PARAMETERS[value.conditionType];
    const request: AlertRuleRequest = {
      conditionType: value.conditionType,
      count: parameters.count ? value.count : null,
      threshold: parameters.threshold ? value.threshold : null,
      minutes: parameters.minutes ? value.minutes : null,
    };
    const { deviceId, task } = this.data;
    const ruleId = this.editedRuleId();
    const request$ =
      ruleId !== null
        ? this.alertsService.updateRule(deviceId, task.id, ruleId, request)
        : this.alertsService.createRule(deviceId, task.id, request);
    request$.subscribe({
      next: () => {
        this.cancelEdit();
        this.refresh();
      },
      error: (err) => this.errorMessage.set(err.error?.detail || 'Could not save the alert rule.'),
    });
  }

  protected toggle(rule: AlertRuleResponse): void {
    const { deviceId, task } = this.data;
    const request$ = rule.isEnabled
      ? this.alertsService.disableRule(deviceId, task.id, rule.id)
      : this.alertsService.enableRule(deviceId, task.id, rule.id);
    request$.subscribe({ next: () => this.refresh(), error: () => this.showError() });
  }

  protected delete(rule: AlertRuleResponse): void {
    this.alertsService.deleteRule(this.data.deviceId, this.data.task.id, rule.id).subscribe({
      next: () => {
        if (this.editedRuleId() === rule.id) this.cancelEdit();
        this.refresh();
      },
      error: () => this.showError(),
    });
  }

  protected close(): void {
    this.dialogRef.close(true);
  }

  private refresh(): void {
    this.errorMessage.set('');
    this.reload.update((value) => value + 1);
  }

  private showError(): void {
    this.errorMessage.set('Could not update the alert rule.');
  }
}

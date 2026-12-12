import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { DIALOG_DATA, DialogRef } from '@angular/cdk/dialog';
import { MonitoringTasksService } from '../../../../services/monitoring-tasks-service';
import { AlertsService } from '../../../../services/alerts-service';
import { AlertConditionType } from '../../../../models/alerts/alert-condition-type';
import { PingMonitoringTaskResponse } from '../../../../models/tasks/monitoring-task-response';
import {
  AI_SENSITIVITY_DESCRIPTIONS,
  AI_SENSITIVITY_LABELS,
  AiSensitivity,
} from '../../../../models/tasks/ai-sensitivity';

interface AiAnalysisDialogData {
  deviceId: number;
  task: PingMonitoringTaskResponse;
}

@Component({
  selector: 'app-ai-analysis-dialog',
  imports: [ReactiveFormsModule],
  templateUrl: './ai-analysis-dialog.html',
  styleUrl: './ai-analysis-dialog.scss',
})
export class AiAnalysisDialog {
  private readonly fb = inject(FormBuilder);
  private readonly dialogRef = inject(DialogRef);
  private readonly taskService = inject(MonitoringTasksService);
  private readonly alertsService = inject(AlertsService);

  protected readonly data = inject<AiAnalysisDialogData>(DIALOG_DATA);

  protected readonly sensitivities = Object.values(AiSensitivity);
  protected readonly AI_SENSITIVITY_LABELS = AI_SENSITIVITY_LABELS;
  protected readonly AI_SENSITIVITY_DESCRIPTIONS = AI_SENSITIVITY_DESCRIPTIONS;

  protected readonly errorMessage = signal('');
  protected readonly aiAnalysisForm = this.fb.nonNullable.group({
    enabled: [this.data.task.aiAnalysisEnabled],
    sensitivity: [this.data.task.aiSensitivity],
    notifyOnAnomaly: [true],
  });

  constructor() {
    this.alertsService
      .getRules(this.data.deviceId, this.data.task.id)
      .pipe(takeUntilDestroyed())
      .subscribe((rules) => {
        const aiRule = rules.find((rule) => rule.conditionType === AlertConditionType.AI_ANOMALY);
        if (aiRule) this.aiAnalysisForm.controls.notifyOnAnomaly.setValue(aiRule.isEnabled);
      });
  }

  protected cancel(): void {
    this.dialogRef.close(false);
  }

  protected submit(): void {
    const { enabled, sensitivity, notifyOnAnomaly } = this.aiAnalysisForm.getRawValue();
    const { deviceId, task } = this.data;
    const request$ = enabled
      ? this.taskService.enableAiAnalysis(deviceId, task.id, { sensitivity, notifyOnAnomaly })
      : this.taskService.disableAiAnalysis(deviceId, task.id);

    request$.subscribe({
      next: () => this.dialogRef.close(true),
      error: (err) =>
        this.errorMessage.set(
          err.error?.detail || 'An error occurred while saving the AI analysis settings.',
        ),
    });
  }
}

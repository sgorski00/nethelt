import { Component, computed, inject, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { DatePipe, DecimalPipe } from '@angular/common';
import { ActivatedRoute } from '@angular/router';
import { of, switchMap } from 'rxjs';
import { DeviceService } from '../../../services/device-service';
import { MonitoringTasksService } from '../../../services/monitoring-tasks-service';
import { AlertsService } from '../../../services/alerts-service';
import { TASK_TYPE_LABELS } from '../../../models/tasks/task-type';
import { FiltersPanel } from '../../shared/filters-panel/filters-panel';
import { Pagination } from '../../shared/pagination/pagination';

@Component({
  selector: 'app-alerts',
  imports: [FiltersPanel, Pagination, DatePipe, DecimalPipe],
  templateUrl: './alerts.html',
})
export class Alerts {
  private readonly route = inject(ActivatedRoute);
  private readonly deviceService = inject(DeviceService);
  private readonly tasksService = inject(MonitoringTasksService);
  private readonly alertsService = inject(AlertsService);

  protected readonly TASK_TYPE_LABELS = TASK_TYPE_LABELS;
  protected readonly pageSizes = [10, 20, 50, 100];

  protected readonly selectedDeviceId = signal(this.numberParam('deviceId'));
  protected readonly selectedTaskId = signal(this.numberParam('taskId'));
  protected readonly activeOnly = signal(
    this.route.snapshot.queryParamMap.get('active') === 'true',
  );
  protected readonly page = signal(0);
  protected readonly pageSize = signal(20);
  protected readonly hasFilters = computed(
    () => this.selectedDeviceId() !== undefined || this.activeOnly(),
  );

  protected readonly devices = toSignal(this.deviceService.getDevicesList(), { initialValue: [] });
  protected readonly tasks = toSignal(
    toObservable(this.selectedDeviceId).pipe(
      switchMap((deviceId) =>
        deviceId !== undefined ? this.tasksService.getTasks(deviceId) : of([]),
      ),
    ),
    { initialValue: [] },
  );
  protected readonly alerts = toSignal(
    toObservable(
      computed(() => ({
        deviceId: this.selectedDeviceId(),
        taskId: this.selectedTaskId(),
        active: this.activeOnly(),
        page: this.page(),
        size: this.pageSize(),
      })),
    ).pipe(switchMap((filters) => this.alertsService.getAlerts(filters))),
  );

  protected onDeviceChange(event: Event): void {
    this.selectedDeviceId.set(this.toNumber((event.target as HTMLSelectElement).value));
    this.selectedTaskId.set(undefined);
    this.page.set(0);
  }

  protected onTaskChange(event: Event): void {
    this.selectedTaskId.set(this.toNumber((event.target as HTMLSelectElement).value));
    this.page.set(0);
  }

  protected onActiveOnlyChange(event: Event): void {
    this.activeOnly.set((event.target as HTMLInputElement).checked);
    this.page.set(0);
  }

  protected onPageChange(page: number): void {
    this.page.set(page);
  }

  protected onPageSizeChange(event: Event): void {
    this.pageSize.set(Number((event.target as HTMLSelectElement).value));
    this.page.set(0);
  }

  private numberParam(name: string): number | undefined {
    return this.toNumber(this.route.snapshot.queryParamMap.get(name) ?? '');
  }

  private toNumber(value: string): number | undefined {
    return value ? Number(value) : undefined;
  }
}

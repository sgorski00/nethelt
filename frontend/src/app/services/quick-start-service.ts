import { computed, effect, inject, Injectable, signal, untracked } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { NavigationEnd, Router } from '@angular/router';
import { catchError, filter, forkJoin, map, Observable, of, switchMap } from 'rxjs';
import { environment } from '../../environments/environment';
import { NetworkContextService } from './network-context-service';
import { AgentService } from './agent-service';
import { DeviceService } from './device-service';
import { MonitoringTasksService } from './monitoring-tasks-service';
import { AgentConnectionState } from '../models/agent/agent-connection-state';
import {
  QuickStartResponse,
  QuickStartStep,
  QuickStartStepId,
} from '../models/quick-start/quick-start';

const STEPS: Omit<QuickStartStep, 'done'>[] = [
  { id: 'CREATE_NETWORK', title: 'Create and select a network', link: '/networks' },
  { id: 'CREATE_AGENT', title: 'Create the agent', link: '/console/agent' },
  { id: 'INSTALL_AGENT', title: 'Install the agent', link: '/console/agent' },
  { id: 'ADD_DEVICE', title: 'Add a device', link: '/console/devices' },
  { id: 'ADD_TASK', title: 'Add a monitoring task', link: '/console/tasks' },
  { id: 'OPEN_DASHBOARD', title: 'Open the dashboard', link: '/console/metrics' },
];

// A step is saved as completed as soon as it is found in the data, so the progress never goes back
@Injectable({
  providedIn: 'root',
})
export class QuickStartService {
  private readonly httpClient = inject(HttpClient);
  private readonly networkContext = inject(NetworkContextService);
  private readonly agentService = inject(AgentService);
  private readonly deviceService = inject(DeviceService);
  private readonly tasksService = inject(MonitoringTasksService);
  private readonly quickStartUrl = `${environment.apiUrl}/quick-start`;

  private readonly saved = signal<QuickStartResponse | null>(null);
  private readonly loaded = computed(() => this.saved() !== null);
  private stepsBeforeLoad: QuickStartStepId[] = [];

  public readonly steps = computed<QuickStartStep[]>(() => {
    const completed = this.saved()?.completedSteps ?? [];
    return STEPS.map((step) => ({ ...step, done: completed.includes(step.id) }));
  });
  public readonly doneCount = computed(() => this.steps().filter((step) => step.done).length);
  public readonly finished = computed(() => this.loaded() && this.doneCount() === STEPS.length);
  public readonly visible = computed(() => this.saved()?.hidden === false && !this.finished());
  public readonly canReopen = computed(() => this.saved()?.hidden === true && !this.finished());

  constructor() {
    inject(Router)
      .events.pipe(filter((event) => event instanceof NavigationEnd))
      .subscribe(() => this.refresh());

    effect(() => {
      this.networkContext.activeNetwork();
      if (this.loaded()) untracked(() => this.refresh());
    });
  }

  public load(): void {
    this.httpClient.get<QuickStartResponse>(this.quickStartUrl).subscribe((quickStart) => {
      this.saved.set(quickStart);
      this.markAsDone(...this.stepsBeforeLoad);
      this.stepsBeforeLoad = [];
    });
  }

  public clear(): void {
    this.saved.set(null);
    this.stepsBeforeLoad = [];
  }

  public refresh(): void {
    if (!this.loaded() || this.finished() || this.networkContext.getActiveNetworkId() === null) {
      return;
    }

    this.markAsDone('CREATE_NETWORK');
    forkJoin([this.detectAgentSteps(), this.detectDeviceSteps()]).subscribe((found) =>
      this.markAsDone(...found.flat()),
    );
  }

  public setHidden(hidden: boolean): void {
    this.httpClient
      .put<QuickStartResponse>(`${this.quickStartUrl}/hidden`, { hidden })
      .subscribe((quickStart) => this.saved.set(quickStart));
  }

  public markAsDone(...steps: QuickStartStepId[]): void {
    const saved = this.saved();
    if (!saved) {
      this.stepsBeforeLoad.push(...steps);
      return;
    }
    const newSteps = steps.filter((step) => !saved.completedSteps.includes(step));
    if (newSteps.length === 0) return;

    // Shown at once, before the server answers
    this.saved.set({ ...saved, completedSteps: [...saved.completedSteps, ...newSteps] });
    this.httpClient
      .put<QuickStartResponse>(`${this.quickStartUrl}/completed-steps`, { steps: newSteps })
      .subscribe((quickStart) => this.saved.set(quickStart));
  }

  private detectAgentSteps(): Observable<QuickStartStepId[]> {
    return this.agentService.getAgent().pipe(
      map((agent): QuickStartStepId[] =>
        agent.connectionState === AgentConnectionState.NEVER_CONNECTED
          ? ['CREATE_AGENT']
          : ['CREATE_AGENT', 'INSTALL_AGENT'],
      ),
      catchError(() => of([])),
    );
  }

  private detectDeviceSteps(): Observable<QuickStartStepId[]> {
    return this.deviceService.getDevicesList().pipe(
      switchMap((devices) =>
        devices.length === 0
          ? of([])
          : forkJoin(devices.map((device) => this.tasksService.getTasks(device.id))),
      ),
      map((tasksPerDevice): QuickStartStepId[] => {
        if (tasksPerDevice.length === 0) return [];
        return tasksPerDevice.some((tasks) => tasks.length > 0)
          ? ['ADD_DEVICE', 'ADD_TASK']
          : ['ADD_DEVICE'];
      }),
      catchError(() => of([])),
    );
  }
}

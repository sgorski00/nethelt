import { computed, inject, Injectable, signal } from '@angular/core';
import { catchError, forkJoin, map, Observable, of, switchMap } from 'rxjs';
import { NetworkContextService } from './network-context-service';
import { AgentService } from './agent-service';
import { DeviceService } from './device-service';
import { MonitoringTasksService } from './monitoring-tasks-service';
import { AgentConnectionState } from '../models/agent/agent-connection-state';

const HIDDEN_KEY = 'quickStartHidden';
const DASHBOARD_OPENED_KEY = 'quickStartDashboardOpened';

export interface QuickStartStep {
  title: string;
  link: string;
  done: boolean;
}

interface NetworkProgress {
  agentCreated: boolean;
  agentConnected: boolean;
  deviceAdded: boolean;
  taskAdded: boolean;
}

const NO_PROGRESS: NetworkProgress = {
  agentCreated: false,
  agentConnected: false,
  deviceAdded: false,
  taskAdded: false,
};

@Injectable({
  providedIn: 'root',
})
export class QuickStartService {
  private readonly networkContext = inject(NetworkContextService);
  private readonly agentService = inject(AgentService);
  private readonly deviceService = inject(DeviceService);
  private readonly tasksService = inject(MonitoringTasksService);

  private readonly progress = signal(NO_PROGRESS);
  private readonly dashboardOpened = signal(localStorage.getItem(DASHBOARD_OPENED_KEY) === 'true');
  public readonly hidden = signal(localStorage.getItem(HIDDEN_KEY) === 'true');

  public readonly steps = computed<QuickStartStep[]>(() => {
    const progress = this.progress();
    return [
      {
        title: 'Create and select a network',
        link: '/networks',
        done: this.networkContext.activeNetwork() !== null,
      },
      { title: 'Create the agent', link: '/console/agent', done: progress.agentCreated },
      { title: 'Install the agent', link: '/console/agent', done: progress.agentConnected },
      { title: 'Add a device', link: '/console/devices', done: progress.deviceAdded },
      { title: 'Add a monitoring task', link: '/console/tasks', done: progress.taskAdded },
      { title: 'Open the dashboard', link: '/console/metrics', done: this.dashboardOpened() },
    ];
  });
  public readonly doneCount = computed(() => this.steps().filter((step) => step.done).length);

  public refresh(): void {
    if (this.hidden() || this.networkContext.getActiveNetworkId() === null) {
      this.progress.set(NO_PROGRESS);
      return;
    }

    forkJoin({ agent: this.loadAgentState(), device: this.loadDeviceState() }).subscribe(
      ({ agent, device }) => this.progress.set({ ...agent, ...device }),
    );
  }

  public markDashboardOpened(): void {
    this.dashboardOpened.set(true);
    localStorage.setItem(DASHBOARD_OPENED_KEY, 'true');
  }

  public setHidden(hidden: boolean): void {
    this.hidden.set(hidden);
    localStorage.setItem(HIDDEN_KEY, String(hidden));
    if (!hidden) this.refresh();
  }

  private loadAgentState(): Observable<Pick<NetworkProgress, 'agentCreated' | 'agentConnected'>> {
    return this.agentService.getAgent().pipe(
      map((agent) => ({
        agentCreated: true,
        agentConnected: agent.connectionState !== AgentConnectionState.NEVER_CONNECTED,
      })),
      catchError(() => of({ agentCreated: false, agentConnected: false })),
    );
  }

  private loadDeviceState(): Observable<Pick<NetworkProgress, 'deviceAdded' | 'taskAdded'>> {
    return this.deviceService.getDevicesList().pipe(
      switchMap((devices) =>
        devices.length === 0
          ? of([])
          : forkJoin(devices.map((device) => this.tasksService.getTasks(device.id))),
      ),
      map((tasksPerDevice) => ({
        deviceAdded: tasksPerDevice.length > 0,
        taskAdded: tasksPerDevice.some((tasks) => tasks.length > 0),
      })),
      catchError(() => of({ deviceAdded: false, taskAdded: false })),
    );
  }
}

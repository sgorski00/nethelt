import { Routes } from '@angular/router';
import { hasAgentGuard, noAgentGuard } from '../../guards/agent-guard';

export const consoleRoutes: Routes = [
  {
    path: '',
    loadComponent: () => import('./console').then((m) => m.Console),
    children: [
      {
        path: 'agent',
        canActivate: [hasAgentGuard],
        loadComponent: () => import('./agent/agent').then((m) => m.Agent),
      },
      {
        path: 'agent/create',
        canActivate: [noAgentGuard],
        loadComponent: () => import('./agent/create-agent/create-agent').then((m) => m.CreateAgent),
      },
      {
        path: 'discovery',
        canActivate: [hasAgentGuard],
        loadComponent: () => import('./discovery/discovery').then((m) => m.Discovery),
      },
      {
        path: 'devices',
        loadComponent: () => import('./devices/devices').then((m) => m.Devices),
      },
      {
        path: 'tasks',
        loadComponent: () => import('./tasks/tasks').then((m) => m.Tasks),
      },
      {
        path: 'results',
        loadComponent: () => import('./results/results').then((m) => m.Results),
      },
      {
        path: 'alerts',
        loadComponent: () => import('./alerts/alerts').then((m) => m.Alerts),
      },
      {
        path: 'metrics',
        loadComponent: () => import('./metrics/metrics').then((m) => m.Metrics),
      },
    ],
  },
];

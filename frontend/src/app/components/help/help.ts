import { Component, inject } from '@angular/core';
import { QuickStartService } from '../../services/quick-start-service';

interface HelpItem {
  icon: string;
  title: string;
  text: string;
}

@Component({
  selector: 'app-help',
  templateUrl: './help.html',
  styleUrl: './help.scss',
})
export class Help {
  protected readonly quickStart = inject(QuickStartService);

  protected readonly views: HelpItem[] = [
    {
      icon: 'fa-solid fa-diagram-project',
      title: 'Networks',
      text: 'A network is a place you monitor, for example an office. Select it in the top bar to work with it.',
    },
    {
      icon: 'fa-solid fa-plug',
      title: 'Agent',
      text: 'A small app installed on one computer in the network. It runs the checks and sends the results. Each network has one agent.',
    },
    {
      icon: 'fa-solid fa-server',
      title: 'Devices',
      text: 'Things you want to watch: routers, servers, PCs, phones. Each device has a name and an IP address.',
    },
    {
      icon: 'fa-solid fa-satellite-dish',
      title: 'Discovery',
      text: 'Scans an IP range in your network and shows devices that answer. Add them with one click.',
    },
    {
      icon: 'fa-solid fa-list-check',
      title: 'Monitoring Tasks',
      text: 'Checks run on a device every few seconds. Here you also set alert rules and AI analysis.',
    },
    {
      icon: 'fa-solid fa-table-list',
      title: 'Monitoring Results',
      text: 'Every single check with its time, status and response time.',
    },
    {
      icon: 'fa-solid fa-chart-line',
      title: 'Monitoring Metrics',
      text: 'The dashboard: uptime, response time and AI anomalies on charts.',
    },
    {
      icon: 'fa-solid fa-bell',
      title: 'Alerts',
      text: 'Alerts fired by your rules. You get a notification in the app or by email.',
    },
  ];

  protected readonly taskTypes: HelpItem[] = [
    {
      icon: 'fa-solid fa-satellite',
      title: 'Ping',
      text: 'Checks if the device answers and how fast. Use it for any device. Only ping tasks can use AI analysis.',
    },
    {
      icon: 'fa-solid fa-ethernet',
      title: 'Telnet',
      text: 'Checks if a port is open, for example 22 for SSH or 3306 for a database.',
    },
    {
      icon: 'fa-solid fa-globe',
      title: 'HTTP healthcheck',
      text: 'Sends a request to a website or API and checks the status code, for example 200.',
    },
  ];
}

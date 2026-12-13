import { Component, computed, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AGENT_RELEASES_URL } from '../../services/agent-release-service';

const GITHUB_URL = 'https://github.com/sgorski00/nethelt';

interface Feature {
  icon: string;
  title: string;
  text: string;
}

interface Screenshot {
  id: string;
  label: string;
  caption: string;
}

@Component({
  selector: 'app-landing',
  imports: [RouterLink],
  templateUrl: './landing.html',
  styleUrl: './landing.scss',
})
export class Landing {
  protected readonly githubUrl = GITHUB_URL;
  protected readonly agentDownloadUrl = `${AGENT_RELEASES_URL}/latest`;

  protected readonly features: Feature[] = [
    {
      icon: 'fa-solid fa-list-check',
      title: 'Ping, Telnet and HTTP checks',
      text: 'Check if a device answers, if a port is open and if a website or API works.',
    },
    {
      icon: 'fa-solid fa-chart-line',
      title: 'Clear charts',
      text: 'Response time, packet loss and uptime of every device in one place.',
    },
    {
      icon: 'fa-solid fa-plug',
      title: 'Agent inside your network',
      text: 'A small app on one computer runs the checks. You do not open any ports.',
    },
    {
      icon: 'fa-solid fa-bell',
      title: 'Alerts',
      text: 'Set your own rules and get a notification in the app or by email.',
    },
    {
      icon: 'fa-solid fa-wand-magic-sparkles',
      title: 'AI anomaly detection',
      text: 'Learns what is normal for each device and tells you when something looks off.',
    },
    {
      icon: 'fa-solid fa-satellite-dish',
      title: 'Device discovery',
      text: 'Scan your network and add the devices it finds with one click.',
    },
  ];

  protected readonly steps: Feature[] = [
    {
      icon: 'fa-solid fa-diagram-project',
      title: 'Create a network',
      text: 'Sign up and add the network you want to watch, for example your office or home.',
    },
    {
      icon: 'fa-solid fa-download',
      title: 'Install the agent',
      text: 'Install the agent on one computer in that network. It takes a few minutes.',
    },
    {
      icon: 'fa-solid fa-gauge-high',
      title: 'Watch your devices',
      text: 'Add devices and checks. Results, charts and alerts show up right away.',
    },
  ];

  protected readonly screenshots: Screenshot[] = [
    { id: 'devices', label: 'Devices', caption: 'All devices of your network in one list.' },
    { id: 'results', label: 'Results', caption: 'Every check with its status and response time.' },
    { id: 'alerts', label: 'Alerts', caption: 'Alerts that tell you what broke and when.' },
    { id: 'ai', label: 'AI anomalies', caption: 'Unusual behaviour found by the AI model.' },
  ];

  protected readonly selectedScreenshot = signal(this.screenshots[0]);
  protected readonly screenshotSrc = computed(() => `landing/${this.selectedScreenshot().id}.png`);
}

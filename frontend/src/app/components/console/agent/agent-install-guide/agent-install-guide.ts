import { Component, computed, inject, input, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import {
  AGENT_INSTALL_SCRIPT_URL,
  AGENT_RELEASES_URL,
  AgentReleaseService,
} from '../../../../services/agent-release-service';
import { CopyField } from '../../../shared/copy-field/copy-field';

type Platform = 'linux' | 'macos' | 'windows';

const TOKEN_PLACEHOLDER = '<YOUR_TOKEN>';

@Component({
  selector: 'app-agent-install-guide',
  imports: [CopyField],
  templateUrl: './agent-install-guide.html',
  styleUrl: './agent-install-guide.scss',
})
export class AgentInstallGuide {
  private readonly agentReleaseService = inject(AgentReleaseService);

  readonly token = input('');
  readonly connected = input(false);

  protected readonly platforms: { id: Platform; label: string; icon: string }[] = [
    { id: 'linux', label: 'Linux', icon: 'fa-brands fa-linux' },
    { id: 'macos', label: 'macOS', icon: 'fa-brands fa-apple' },
    { id: 'windows', label: 'Windows', icon: 'fa-brands fa-windows' },
  ];
  protected readonly platform = signal<Platform>(detectPlatform());

  protected readonly windowsInstaller = toSignal(
    this.agentReleaseService.getLatestWindowsInstaller(),
  );
  protected readonly releasesUrl = `${AGENT_RELEASES_URL}/latest`;
  protected readonly installCommand = `curl -fsSL ${AGENT_INSTALL_SCRIPT_URL} | sudo bash`;

  private readonly tokenOrPlaceholder = computed(() => this.token() || TOKEN_PLACEHOLDER);
  protected readonly unixRegisterCommand = computed(
    () => `echo '${this.tokenOrPlaceholder()}' | sudo nethelt auth register --stdin`,
  );
  protected readonly windowsRegisterCommand = computed(
    () => `'${this.tokenOrPlaceholder()}' | nethelt auth register --stdin`,
  );
}

function detectPlatform(): Platform {
  const userAgent = navigator.userAgent;
  if (/Windows/i.test(userAgent)) return 'windows';
  if (/Mac/i.test(userAgent)) return 'macos';
  return 'linux';
}

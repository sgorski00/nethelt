import { inject, Injectable } from '@angular/core';
import { HttpBackend, HttpClient } from '@angular/common/http';
import { catchError, map, Observable, of, shareReplay } from 'rxjs';

export const AGENT_RELEASES_URL = 'https://github.com/sgorski00/nethelt/releases';
export const AGENT_INSTALL_SCRIPT_URL = `${AGENT_RELEASES_URL}/latest/download/install.sh`;

const GITHUB_RELEASES_API_URL = 'https://api.github.com/repos/sgorski00/nethelt/releases';
const AGENT_RELEASE_TAG_PREFIX = 'client-v';
const WINDOWS_INSTALLER_SUFFIX = '-windows-x64.exe';

interface GitHubRelease {
  tag_name: string;
  draft: boolean;
  prerelease: boolean;
  assets: { name: string; browser_download_url: string }[];
}

export interface AgentInstaller {
  version: string;
  url: string;
}

@Injectable({
  providedIn: 'root',
})
export class AgentReleaseService {
  // without interceptors, so the user's access token is not sent to GitHub
  private readonly httpClient = new HttpClient(inject(HttpBackend));

  private readonly windowsInstaller$ = this.httpClient
    .get<GitHubRelease[]>(GITHUB_RELEASES_API_URL)
    .pipe(
      map((releases) => findWindowsInstaller(releases)),
      catchError(() => of(undefined)),
      shareReplay(1),
    );

  public getLatestWindowsInstaller(): Observable<AgentInstaller | undefined> {
    return this.windowsInstaller$;
  }
}

function findWindowsInstaller(releases: GitHubRelease[]): AgentInstaller | undefined {
  const release = releases.find(
    (r) => !r.draft && !r.prerelease && r.tag_name.startsWith(AGENT_RELEASE_TAG_PREFIX),
  );
  const asset = release?.assets.find((a) => a.name.endsWith(WINDOWS_INSTALLER_SUFFIX));
  if (!release || !asset) return undefined;

  return {
    version: release.tag_name.slice(AGENT_RELEASE_TAG_PREFIX.length),
    url: asset.browser_download_url,
  };
}

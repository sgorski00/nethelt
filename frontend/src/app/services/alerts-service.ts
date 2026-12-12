import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { NetworkContextService } from './network-context-service';
import { PageResponse } from '../models/general/page-response';
import { AlertResponse } from '../models/alerts/alert-response';
import { AlertRuleRequest } from '../models/alerts/alert-rule-request';
import { AlertRuleResponse } from '../models/alerts/alert-rule-response';

export interface AlertFilters {
  deviceId?: number;
  taskId?: number;
  active: boolean;
  page: number;
  size: number;
}

@Injectable({
  providedIn: 'root',
})
export class AlertsService {
  private readonly activeNetworkContext = inject(NetworkContextService);
  private readonly httpClient = inject(HttpClient);

  private get networkUrl(): string {
    const networkId = this.activeNetworkContext.getActiveNetworkId();
    return `${environment.apiUrl}/networks/${networkId}`;
  }

  private rulesUrl(deviceId: number, taskId: number): string {
    return `${this.networkUrl}/devices/${deviceId}/tasks/${taskId}/alert-rules`;
  }

  public getAlerts(filters: AlertFilters): Observable<PageResponse<AlertResponse>> {
    let params = new HttpParams()
      .set('active', filters.active)
      .set('page', filters.page)
      .set('size', filters.size);
    if (filters.deviceId !== undefined) params = params.set('deviceId', filters.deviceId);
    if (filters.taskId !== undefined) params = params.set('taskId', filters.taskId);
    return this.httpClient.get<PageResponse<AlertResponse>>(`${this.networkUrl}/alerts`, {
      params,
    });
  }

  public getActiveAlerts(): Observable<AlertResponse[]> {
    return this.httpClient.get<AlertResponse[]>(`${this.networkUrl}/alerts/active`);
  }

  public getRules(deviceId: number, taskId: number): Observable<AlertRuleResponse[]> {
    return this.httpClient.get<AlertRuleResponse[]>(this.rulesUrl(deviceId, taskId));
  }

  public createRule(
    deviceId: number,
    taskId: number,
    request: AlertRuleRequest,
  ): Observable<AlertRuleResponse> {
    return this.httpClient.post<AlertRuleResponse>(this.rulesUrl(deviceId, taskId), request);
  }

  public updateRule(
    deviceId: number,
    taskId: number,
    ruleId: number,
    request: AlertRuleRequest,
  ): Observable<AlertRuleResponse> {
    return this.httpClient.put<AlertRuleResponse>(
      `${this.rulesUrl(deviceId, taskId)}/${ruleId}`,
      request,
    );
  }

  public enableRule(deviceId: number, taskId: number, ruleId: number) {
    return this.httpClient.patch<AlertRuleResponse>(
      `${this.rulesUrl(deviceId, taskId)}/${ruleId}/enable`,
      {},
    );
  }

  public disableRule(deviceId: number, taskId: number, ruleId: number) {
    return this.httpClient.patch<AlertRuleResponse>(
      `${this.rulesUrl(deviceId, taskId)}/${ruleId}/disable`,
      {},
    );
  }

  public deleteRule(deviceId: number, taskId: number, ruleId: number): Observable<void> {
    return this.httpClient.delete<void>(`${this.rulesUrl(deviceId, taskId)}/${ruleId}`);
  }
}

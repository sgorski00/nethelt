import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { PageResponse } from '../models/general/page-response';
import { ErrorLog, ErrorLogFilter, ErrorLogSummary } from '../models/admin/error-log';

@Injectable({
  providedIn: 'root',
})
export class AdminErrorLogService {
  private readonly errorLogsUrl = `${environment.apiUrl}/admin/error-logs`;
  private readonly httpClient = inject(HttpClient);

  public getErrorLogs(
    filter: ErrorLogFilter = {},
    sort = 'occurredAt,desc',
    page = 0,
    size = 20,
  ): Observable<PageResponse<ErrorLogSummary>> {
    let params = new HttpParams()
      .set('sort', sort)
      .set('page', page.toString())
      .set('size', size.toString());
    if (filter.from) params = params.set('from', filter.from);
    if (filter.to) params = params.set('to', filter.to);
    if (filter.search) params = params.set('search', filter.search);

    return this.httpClient.get<PageResponse<ErrorLogSummary>>(this.errorLogsUrl, { params });
  }

  public getErrorLog(errorLogId: number): Observable<ErrorLog> {
    return this.httpClient.get<ErrorLog>(`${this.errorLogsUrl}/${errorLogId}`);
  }
}

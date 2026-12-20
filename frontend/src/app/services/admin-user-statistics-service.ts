import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { UserStatistics } from '../models/admin/user-statistics';

@Injectable({
  providedIn: 'root',
})
export class AdminUserStatisticsService {
  private readonly statisticsUrl = `${environment.apiUrl}/admin/user-statistics`;
  private readonly httpClient = inject(HttpClient);

  /** from and to are UTC days (yyyy-MM-dd) */
  public getStatistics(from: string, to: string): Observable<UserStatistics> {
    const params = new HttpParams().set('from', from).set('to', to);
    return this.httpClient.get<UserStatistics>(this.statisticsUrl, { params });
  }
}

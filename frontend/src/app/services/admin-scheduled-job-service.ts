import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { ScheduledJob } from '../models/admin/scheduled-job';

@Injectable({
  providedIn: 'root',
})
export class AdminScheduledJobService {
  private readonly scheduledJobsUrl = `${environment.apiUrl}/admin/scheduled-jobs`;
  private readonly httpClient = inject(HttpClient);

  public getJobs(): Observable<ScheduledJob[]> {
    return this.httpClient.get<ScheduledJob[]>(this.scheduledJobsUrl);
  }

  public runJob(jobId: string): Observable<void> {
    return this.httpClient.post<void>(`${this.scheduledJobsUrl}/${jobId}/run`, null);
  }
}

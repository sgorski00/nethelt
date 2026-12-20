import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { PageResponse } from '../models/general/page-response';
import { AdminUser, AdminUserFilter } from '../models/admin/admin-user';

@Injectable({
  providedIn: 'root',
})
export class AdminUserService {
  private readonly usersUrl = `${environment.apiUrl}/admin/users`;
  private readonly httpClient = inject(HttpClient);

  public getUsers(
    filter: AdminUserFilter = {},
    sort = 'createdAt,desc',
    page = 0,
    size = 20,
  ): Observable<PageResponse<AdminUser>> {
    let params = new HttpParams()
      .set('sort', sort)
      .set('page', page.toString())
      .set('size', size.toString());
    if (filter.search) params = params.set('search', filter.search);
    if (filter.role) params = params.set('role', filter.role);
    if (filter.status) params = params.set('status', filter.status);

    return this.httpClient.get<PageResponse<AdminUser>>(this.usersUrl, { params });
  }
}

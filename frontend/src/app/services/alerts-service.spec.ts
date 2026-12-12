import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '../../environments/environment';
import { AlertsService } from './alerts-service';
import { NetworkContextService } from './network-context-service';
import { AlertConditionType } from '../models/alerts/alert-condition-type';

describe('AlertsService', () => {
  const networkUrl = `${environment.apiUrl}/networks/3`;
  let service: AlertsService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: NetworkContextService, useValue: { getActiveNetworkId: () => 3 } },
      ],
    });
    service = TestBed.inject(AlertsService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('sends only filled alert filters', () => {
    service.getAlerts({ deviceId: 5, active: true, page: 0, size: 20 }).subscribe();

    const req = httpMock.expectOne((r) => r.url === `${networkUrl}/alerts`);
    expect(req.request.params.get('deviceId')).toBe('5');
    expect(req.request.params.has('taskId')).toBe(false);
    expect(req.request.params.get('active')).toBe('true');
    req.flush({ content: [] });
  });

  it('creates a rule of the task', () => {
    const request = {
      conditionType: AlertConditionType.NO_DATA_FOR,
      count: null,
      threshold: null,
      minutes: 10,
    };
    service.createRule(5, 7, request).subscribe();

    const req = httpMock.expectOne({
      method: 'POST',
      url: `${networkUrl}/devices/5/tasks/7/alert-rules`,
    });
    expect(req.request.body).toEqual(request);
    req.flush({});
  });
});

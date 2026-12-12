import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '../../environments/environment';
import { MonitoringTasksService } from './monitoring-tasks-service';
import { NetworkContextService } from './network-context-service';
import { AiSensitivity } from '../models/tasks/ai-sensitivity';

describe('MonitoringTasksService', () => {
  const tasksUrl = `${environment.apiUrl}/networks/3/devices/5/tasks`;
  let service: MonitoringTasksService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: NetworkContextService, useValue: { getActiveNetworkId: () => 3 } },
      ],
    });
    service = TestBed.inject(MonitoringTasksService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('enables AI analysis with the selected sensitivity', () => {
    service
      .enableAiAnalysis(5, 7, { sensitivity: AiSensitivity.HIGH, notifyOnAnomaly: true })
      .subscribe();

    const req = httpMock.expectOne({ method: 'PATCH', url: `${tasksUrl}/7/ai-analysis/enable` });
    expect(req.request.body).toEqual({ sensitivity: AiSensitivity.HIGH, notifyOnAnomaly: true });
    req.flush({});
  });

  it('disables AI analysis', () => {
    service.disableAiAnalysis(5, 7).subscribe();

    httpMock.expectOne({ method: 'PATCH', url: `${tasksUrl}/7/ai-analysis/disable` }).flush({});
  });
});

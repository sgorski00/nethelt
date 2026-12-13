import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { QuickStartService } from '../services/quick-start-service';
import { quickStartInterceptor } from './quick-start-interceptor';

describe('quickStartInterceptor', () => {
  const quickStart = { refresh: vi.fn() };
  let http: HttpClient;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    quickStart.refresh.mockReset();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([quickStartInterceptor])),
        provideHttpClientTesting(),
        { provide: QuickStartService, useValue: quickStart },
      ],
    });
    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('refreshes quick start after a change in a network', () => {
    http.post('/api/networks/1/devices', {}).subscribe();
    httpMock.expectOne('/api/networks/1/devices').flush({});

    expect(quickStart.refresh).toHaveBeenCalledTimes(1);
  });

  it('does not refresh after reading data', () => {
    http.get('/api/networks/1/devices').subscribe();
    httpMock.expectOne('/api/networks/1/devices').flush([]);

    expect(quickStart.refresh).not.toHaveBeenCalled();
  });

  it('does not refresh after a failed change', () => {
    http.post('/api/networks/1/devices', {}).subscribe({ error: () => undefined });
    httpMock
      .expectOne('/api/networks/1/devices')
      .flush(null, { status: 400, statusText: 'Bad Request' });

    expect(quickStart.refresh).not.toHaveBeenCalled();
  });

  it('does not refresh after a change outside networks', () => {
    http.put('/api/quick-start/hidden', {}).subscribe();
    httpMock.expectOne('/api/quick-start/hidden').flush({});

    expect(quickStart.refresh).not.toHaveBeenCalled();
  });
});

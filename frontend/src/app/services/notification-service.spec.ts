import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '../../environments/environment';
import { NotificationService } from './notification-service';

describe('NotificationService', () => {
  const telegramUrl = `${environment.apiUrl}/notifications/telegram`;
  let service: NotificationService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(NotificationService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('loads telegram link status', () => {
    service.getTelegramLink().subscribe((res) => expect(res.linked).toBe(true));
    httpMock
      .expectOne({ method: 'GET', url: telegramUrl })
      .flush({ linked: true, linkedAt: '2026-12-19T10:00:00Z' });
  });

  it('starts telegram linking and returns deep link', () => {
    service
      .startTelegramLinking()
      .subscribe((res) => expect(res.deepLink).toBe('https://t.me/bot?start=abc'));
    httpMock
      .expectOne({ method: 'POST', url: `${telegramUrl}/link` })
      .flush({ deepLink: 'https://t.me/bot?start=abc' });
  });

  it('unlinks telegram', () => {
    service.unlinkTelegram().subscribe();
    httpMock.expectOne({ method: 'DELETE', url: telegramUrl }).flush(null);
  });
});

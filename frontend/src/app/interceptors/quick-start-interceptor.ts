import { HttpInterceptorFn, HttpResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { tap } from 'rxjs';
import { QuickStartService } from '../services/quick-start-service';

export const quickStartInterceptor: HttpInterceptorFn = (req, next) => {
  if (req.method === 'GET' || !req.url.includes('/networks/')) {
    return next(req);
  }

  const quickStart = inject(QuickStartService);
  return next(req).pipe(
    tap((event) => {
      if (event instanceof HttpResponse) quickStart.refresh();
    }),
  );
};

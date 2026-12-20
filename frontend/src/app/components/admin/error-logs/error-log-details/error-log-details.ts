import { Component, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { DatePipe } from '@angular/common';
import { DIALOG_DATA, DialogRef } from '@angular/cdk/dialog';
import { catchError, of } from 'rxjs';
import { AdminErrorLogService } from '../../../../services/admin-error-log-service';

export interface ErrorLogDetailsData {
  errorLogId: number;
}

@Component({
  selector: 'app-error-log-details',
  imports: [DatePipe],
  templateUrl: './error-log-details.html',
  styleUrl: './error-log-details.scss',
})
export class ErrorLogDetails {
  private readonly errorLogService = inject(AdminErrorLogService);
  private readonly dialogRef = inject(DialogRef);
  protected readonly data = inject<ErrorLogDetailsData>(DIALOG_DATA);

  protected readonly errorMessage = signal('');
  protected readonly errorLog = toSignal(
    this.errorLogService.getErrorLog(this.data.errorLogId).pipe(
      catchError((err) => {
        this.errorMessage.set(`Failed to load error log: ${err.error?.detail ?? err.message}`);
        return of(null);
      }),
    ),
  );

  protected close(): void {
    this.dialogRef.close();
  }
}

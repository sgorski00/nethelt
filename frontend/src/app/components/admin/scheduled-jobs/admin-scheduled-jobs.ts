import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { AdminScheduledJobService } from '../../../services/admin-scheduled-job-service';
import {
  JOB_TRIGGER_LABELS,
  SCHEDULED_JOB_LABELS,
  ScheduledJob,
} from '../../../models/admin/scheduled-job';

const RUNNING_JOBS_REFRESH_MS = 2000;

@Component({
  selector: 'app-admin-scheduled-jobs',
  imports: [DatePipe],
  templateUrl: './admin-scheduled-jobs.html',
  styleUrl: './admin-scheduled-jobs.scss',
})
export class AdminScheduledJobs implements OnInit {
  private readonly scheduledJobService = inject(AdminScheduledJobService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly JOB_TRIGGER_LABELS = JOB_TRIGGER_LABELS;

  protected readonly jobs = signal<ScheduledJob[] | undefined>(undefined);
  protected readonly errorMessage = signal('');
  protected readonly successMessage = signal('');
  private refreshTimeout?: ReturnType<typeof setTimeout>;

  constructor() {
    this.destroyRef.onDestroy(() => clearTimeout(this.refreshTimeout));
  }

  ngOnInit(): void {
    this.loadJobs();
  }

  protected refresh(): void {
    this.errorMessage.set('');
    this.successMessage.set('');
    this.loadJobs();
  }

  protected runJob(job: ScheduledJob): void {
    this.errorMessage.set('');
    this.successMessage.set('');
    this.scheduledJobService.runJob(job.id).subscribe({
      next: () => {
        this.successMessage.set(`${this.label(job)} started.`);
        this.loadJobs();
      },
      error: (err) => {
        this.errorMessage.set(
          `Failed to run ${this.label(job)}: ${err.error?.detail ?? err.message}`,
        );
        this.loadJobs();
      },
    });
  }

  protected label(job: ScheduledJob): string {
    return SCHEDULED_JOB_LABELS[job.id] ?? job.id;
  }

  protected scheduleText(job: ScheduledJob): string {
    return job.scheduleType === 'CRON' ? `Cron ${job.schedule}` : `Every ${job.schedule}`;
  }

  private loadJobs(): void {
    clearTimeout(this.refreshTimeout);
    this.scheduledJobService.getJobs().subscribe({
      next: (jobs) => {
        this.jobs.set(jobs);
        if (jobs.some((job) => job.running)) {
          this.refreshTimeout = setTimeout(() => this.loadJobs(), RUNNING_JOBS_REFRESH_MS);
        }
      },
      error: (err) => {
        this.jobs.set([]);
        this.errorMessage.set(`Failed to load scheduled jobs: ${err.error?.detail ?? err.message}`);
      },
    });
  }
}

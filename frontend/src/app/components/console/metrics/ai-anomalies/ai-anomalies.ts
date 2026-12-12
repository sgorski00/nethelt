import { Component, input, output } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { AiAnomalyResponse } from '../../../../models/metrics/metrics-response';

@Component({
  selector: 'app-ai-anomalies',
  imports: [DatePipe, DecimalPipe],
  templateUrl: './ai-anomalies.html',
  styleUrl: '../metrics-breakdown/metrics-breakdown.scss',
})
export class AiAnomalies {
  readonly rows = input.required<AiAnomalyResponse[]>();
  readonly taskSelect = output<AiAnomalyResponse>();
}

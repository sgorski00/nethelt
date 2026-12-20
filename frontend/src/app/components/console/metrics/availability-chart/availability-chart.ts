import { Component, computed, inject, input } from '@angular/core';
import { NgxEchartsDirective } from 'ngx-echarts';
import type { EChartsCoreOption } from 'echarts/core';
import { AvailabilityPointResponse } from '../../../../models/metrics/metrics-response';
import { ThemeService } from '../../../../services/theme-service';
import {
  CHART_ZOOM,
  chartThemeOptions,
  chartZoomThemeOptions,
  fillBuckets,
  readChartColors,
  ZOOM_CHART_GRID,
} from '../metrics-chart';

@Component({
  selector: 'app-availability-chart',
  imports: [NgxEchartsDirective],
  template: `<div echarts class="chart" [options]="options" [merge]="data()"></div>`,
  styles: `
    .chart {
      height: 320px;
    }
  `,
})
export class AvailabilityChart {
  private readonly themeService = inject(ThemeService);

  readonly points = input.required<AvailabilityPointResponse[]>();
  readonly from = input.required<string>();
  readonly to = input.required<string>();
  readonly bucketSeconds = input.required<number>();

  protected readonly options: EChartsCoreOption = {
    tooltip: { trigger: 'axis', confine: true },
    legend: { type: 'scroll', top: 0 },
    grid: ZOOM_CHART_GRID,
    dataZoom: CHART_ZOOM,
    xAxis: { type: 'time' },
    yAxis: { type: 'value', minInterval: 1 },
    series: [
      { id: 'successful', name: 'Successful', type: 'bar', stack: 'checks' },
      { id: 'failed', name: 'Failed', type: 'bar', stack: 'checks' },
    ],
  };

  protected readonly data = computed<EChartsCoreOption>(() => {
    const buckets = fillBuckets(this.points(), this.from(), this.to(), this.bucketSeconds());
    // The colors come from CSS tokens, so recompute them whenever the theme changes
    this.themeService.theme();
    const colors = readChartColors();
    const theme = chartThemeOptions(colors);
    return {
      ...theme,
      xAxis: { ...theme.xAxis, min: this.from(), max: this.to() },
      dataZoom: chartZoomThemeOptions(colors),
      series: [
        {
          id: 'successful',
          color: colors.success,
          data: buckets.map(([start, p]) => [start, p?.successful ?? 0]),
        },
        {
          id: 'failed',
          color: colors.failure,
          data: buckets.map(([start, p]) => [start, p ? p.total - p.successful : 0]),
        },
      ],
    };
  });
}

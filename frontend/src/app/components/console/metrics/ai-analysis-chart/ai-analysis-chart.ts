import { Component, computed, inject, input } from '@angular/core';
import { NgxEchartsDirective } from 'ngx-echarts';
import type { EChartsCoreOption } from 'echarts/core';
import { AiAnalysisPointResponse } from '../../../../models/metrics/metrics-response';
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
  selector: 'app-ai-analysis-chart',
  imports: [NgxEchartsDirective],
  template: `<div echarts class="chart" [options]="options" [merge]="data()"></div>`,
  styles: `
    .chart {
      height: 320px;
    }
  `,
})
export class AiAnalysisChart {
  private readonly themeService = inject(ThemeService);

  readonly points = input.required<AiAnalysisPointResponse[]>();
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
      { id: 'normal', name: 'Normal', type: 'bar', stack: 'minutes' },
      { id: 'anomaly', name: 'Anomaly', type: 'bar', stack: 'minutes' },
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
          id: 'normal',
          color: colors.success,
          data: buckets.map(([start, p]) => [start, p ? p.analysed - p.anomalies : 0]),
        },
        {
          id: 'anomaly',
          color: colors.failure,
          data: buckets.map(([start, p]) => [start, p?.anomalies ?? 0]),
        },
      ],
    };
  });
}

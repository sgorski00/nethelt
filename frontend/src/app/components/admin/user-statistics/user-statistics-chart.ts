import { Component, computed, inject, input } from '@angular/core';
import { NgxEchartsDirective } from 'ngx-echarts';
import type { EChartsCoreOption } from 'echarts/core';
import { DailyUserStatistics } from '../../../models/admin/user-statistics';
import { ThemeService } from '../../../services/theme-service';
import {
  CHART_ZOOM,
  chartThemeOptions,
  chartZoomThemeOptions,
  readChartColors,
  ZOOM_CHART_GRID,
} from '../../console/metrics/metrics-chart';

@Component({
  selector: 'app-user-statistics-chart',
  imports: [NgxEchartsDirective],
  template: `<div echarts class="chart" [options]="options" [merge]="data()"></div>`,
  styles: `
    .chart {
      height: 360px;
    }
  `,
})
export class UserStatisticsChart {
  private readonly themeService = inject(ThemeService);

  readonly days = input.required<DailyUserStatistics[]>();

  protected readonly options: EChartsCoreOption = {
    tooltip: { trigger: 'axis', confine: true },
    legend: { top: 0 },
    grid: ZOOM_CHART_GRID,
    dataZoom: CHART_ZOOM,
    xAxis: { type: 'category' },
    yAxis: { type: 'value', minInterval: 1 },
    series: [
      { id: 'active', name: 'Active users', type: 'line', showSymbol: false },
      { id: 'new', name: 'New users', type: 'bar' },
    ],
  };

  protected readonly data = computed<EChartsCoreOption>(() => {
    const days = this.days();
    // The colors come from CSS tokens, so recompute them whenever the theme changes
    this.themeService.theme();
    const colors = readChartColors();
    const theme = chartThemeOptions(colors);
    const style = getComputedStyle(document.documentElement);
    const activeColor = style.getPropertyValue('--chart-users-active').trim();
    const newColor = style.getPropertyValue('--chart-users-new').trim();
    return {
      ...theme,
      xAxis: { ...theme.xAxis, data: days.map((day) => day.date) },
      dataZoom: chartZoomThemeOptions(colors),
      series: [
        { id: 'active', color: activeColor, data: days.map((day) => day.activeUsers) },
        { id: 'new', color: newColor, data: days.map((day) => day.newUsers) },
      ],
    };
  });
}

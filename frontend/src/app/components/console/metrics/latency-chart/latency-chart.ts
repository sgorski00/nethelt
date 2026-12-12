import { Component, computed, inject, input } from '@angular/core';
import { NgxEchartsDirective } from 'ngx-echarts';
import type { EChartsCoreOption } from 'echarts/core';
import {
  AiAnomalyPointResponse,
  LatencyPointResponse,
} from '../../../../models/metrics/metrics-response';
import { TASK_TYPE_LABELS, TaskType } from '../../../../models/tasks/task-type';
import { ThemeService } from '../../../../services/theme-service';
import { CHART_GRID, chartThemeOptions, formatMs, readChartColors } from '../metrics-chart';

const TASK_TYPES = Object.values(TaskType);

const AI_ANOMALIES_NAME = 'AI anomalies';
const AI_WINDOW_MS = 60_000;

const avgName = (type: TaskType) => `${TASK_TYPE_LABELS[type]} avg`;
const p95Name = (type: TaskType) => `${TASK_TYPE_LABELS[type]} p95`;

@Component({
  selector: 'app-latency-chart',
  imports: [NgxEchartsDirective],
  template: `<div echarts class="chart" [options]="options" [merge]="data()"></div>`,
  styles: `
    .chart {
      height: 320px;
    }
  `,
})
export class LatencyChart {
  private readonly themeService = inject(ThemeService);

  readonly points = input.required<LatencyPointResponse[]>();
  readonly from = input.required<string>();
  readonly to = input.required<string>();
  readonly bucketSeconds = input.required<number>();
  readonly aiAnomalies = input<AiAnomalyPointResponse[]>([]);

  protected readonly options: EChartsCoreOption = {
    tooltip: { trigger: 'axis', confine: true, valueFormatter: formatMs },
    legend: {
      type: 'scroll',
      top: 0,
      selected: Object.fromEntries(TASK_TYPES.map((type) => [p95Name(type), false])),
    },
    grid: { ...CHART_GRID, bottom: 64 },
    xAxis: { type: 'time' },
    yAxis: { type: 'value', axisLabel: { formatter: '{value} ms' } },
    dataZoom: [{ type: 'inside' }, { type: 'slider', height: 20, bottom: 12 }],
    series: [
      ...TASK_TYPES.flatMap((type) => [
        { id: `${type}-avg`, name: avgName(type), type: 'line' },
        { id: `${type}-p95`, name: p95Name(type), type: 'line', lineStyle: { type: 'dashed' } },
      ]),
      { id: 'ai-anomalies', name: AI_ANOMALIES_NAME, type: 'line', data: [] },
    ],
  };

  protected readonly data = computed<EChartsCoreOption>(() => {
    const points = this.points();
    const types = TASK_TYPES.filter((type) => points.some((p) => p.type === type));
    const aiAnomalies = this.aiAnomalies();
    this.themeService.theme();
    const colors = readChartColors();
    const theme = chartThemeOptions(colors);
    return {
      ...theme,
      legend: {
        ...theme.legend,
        data: [
          ...types.flatMap((type) => [avgName(type), p95Name(type)]),
          ...(aiAnomalies.length > 0 ? [AI_ANOMALIES_NAME] : []),
        ],
      },
      xAxis: { ...theme.xAxis, min: this.from(), max: this.to() },
      dataZoom: [
        {},
        { textStyle: { color: colors.text }, borderColor: colors.axis, fillerColor: colors.grid },
      ],
      series: [
        ...TASK_TYPES.flatMap((type) => {
          const ofType = points.filter((p) => p.type === type);
          const color = colors.taskTypes[type];
          return [
            { id: `${type}-avg`, color, data: ofType.map((p) => [p.bucketStart, p.avgMs]) },
            { id: `${type}-p95`, color, data: ofType.map((p) => [p.bucketStart, p.p95Ms]) },
          ];
        }),
        {
          id: 'ai-anomalies',
          color: colors.failure,
          markArea: {
            silent: true,
            itemStyle: { color: colors.failure, opacity: 0.2 },
            data: aiAnomalies.map((p) => this.anomalyArea(p)),
          },
        },
      ],
    };
  });

  // A one-minute AI window is wider than the smallest bucket, so the area covers at least a minute
  private anomalyArea(point: AiAnomalyPointResponse) {
    const start = Date.parse(point.bucketStart);
    const width = Math.max(this.bucketSeconds() * 1000, AI_WINDOW_MS);
    return [{ xAxis: start }, { xAxis: start + width }];
  }
}

import React, { useMemo, useState } from 'react';
import * as d3 from 'd3';
import { HtmlMoodEntry, Language } from '../../../types';
import { I18N } from '../../../data/initialData';

interface DailyActivityHeatmapProps {
  entries: HtmlMoodEntry[];
  lang: Language;
}

interface HourBucket {
  hour: number;
  count: number;
  avgScore: number | null;
  pathD: string;
  fill: string | null;
  isPeak: boolean;
}

const HEAT_STOPS = ['#DDD6FE', '#A78BFA', '#7C3AED', '#5B21B6'] as const;

export const DailyActivityHeatmap: React.FC<DailyActivityHeatmapProps> = ({ entries, lang }) => {
  const t = I18N[lang];
  const [hoveredHour, setHoveredHour] = useState<number | null>(null);
  const [pinnedHour, setPinnedHour] = useState<number | null>(null);

  const { buckets, maxCount, peakHour, activeHoursCount } = useMemo(() => {
    const counts = new Array<number>(24).fill(0);
    const sums = new Array<number>(24).fill(0);

    entries.forEach((entry) => {
      const d = new Date(entry.date);
      if (!Number.isNaN(d.getTime())) {
        const h = d.getHours();
        counts[h] += 1;
        sums[h] += entry.score;
      }
    });

    const maxVal = d3.max(counts) ?? 0;
    const activeCount = counts.filter((c) => c > 0).length;

    let bestHour: number | null = null;
    if (maxVal > 0) {
      let bestAvg = -1;
      for (let h = 0; h < 24; h++) {
        if (counts[h] === maxVal) {
          const avg = sums[h] / counts[h];
          if (bestHour === null || avg > bestAvg) {
            bestHour = h;
            bestAvg = avg;
          }
        }
      }
    }

    const colorScale = d3
      .scaleLinear<string>()
      .domain([0, 0.33, 0.66, 1])
      .range([...HEAT_STOPS])
      .interpolate(d3.interpolateRgb);

    const innerRadius = 48;
    const baseOuter = 66;
    const maxExtra = 26;
    const arcGen = d3
      .arc<d3.DefaultArcObject>()
      .padAngle(0.032)
      .cornerRadius(3.5);

    const computed: HourBucket[] = counts.map((count, hour) => {
      const startAngle = (hour / 24) * Math.PI * 2;
      const endAngle = ((hour + 1) / 24) * Math.PI * 2;
      const ratio = maxVal > 0 && count > 0 ? count / maxVal : 0;
      const outerRadius = count > 0 ? baseOuter + 4 + ratio * maxExtra : baseOuter - 4;

      const pathD =
        arcGen({
          innerRadius,
          outerRadius,
          startAngle,
          endAngle,
        }) || '';

      return {
        hour,
        count,
        avgScore: count > 0 ? Number((sums[hour] / count).toFixed(1)) : null,
        pathD,
        fill: count > 0 ? colorScale(ratio) : null,
        isPeak: bestHour === hour,
      };
    });

    return {
      buckets: computed,
      maxCount: maxVal,
      peakHour: bestHour,
      activeHoursCount: activeCount,
    };
  }, [entries]);

  const activeHour = hoveredHour ?? pinnedHour ?? peakHour;
  const activeBucket = activeHour !== null ? buckets[activeHour] : null;
  const isInspecting = hoveredHour !== null || pinnedHour !== null;

  const formatHour = (h: number) => `${String(h).padStart(2, '0')}h`;
  const formatHourRange = (h: number) =>
    `${String(h).padStart(2, '0')}:00–${String((h + 1) % 24).padStart(2, '0')}:00`;

  const cardinalLabels = [
    { hour: 0, label: '00h', x: 0, y: -108, major: true },
    { hour: 3, label: '03h', x: 76, y: -76, major: false },
    { hour: 6, label: '06h', x: 111, y: 3, major: true },
    { hour: 9, label: '09h', x: 76, y: 80, major: false },
    { hour: 12, label: '12h', x: 0, y: 114, major: true },
    { hour: 15, label: '15h', x: -76, y: 80, major: false },
    { hour: 18, label: '18h', x: -111, y: 3, major: true },
    { hour: 21, label: '21h', x: -76, y: -76, major: false },
  ];

  return (
    <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60 space-y-3">
      <div className="flex items-start justify-between gap-2">
        <div>
          <h2 className="text-xs font-semibold text-slate-500 dark:text-slate-400 uppercase tracking-wider">
            {t.dailyActivityTitle}
          </h2>
          <p className="text-[11px] text-slate-400">{t.dailyActivitySubtitle}</p>
        </div>
        {maxCount > 0 && (
          <span className="text-[11px] font-mono tabular-nums font-semibold text-purple-600 dark:text-purple-400 shrink-0">
            {activeHoursCount}/24h
          </span>
        )}
      </div>

      {entries.length === 0 ? (
        <p className="text-xs text-slate-400 py-8 text-center">{t.noData}</p>
      ) : (
        <>
          <div className="relative flex items-center justify-center py-1">
            <svg
              viewBox="-128 -124 256 248"
              className="w-full max-w-[250px] h-auto select-none overflow-visible"
              role="img"
              aria-label={t.dailyActivityTitle}
            >
              {/* Outer 24-hour reference ring */}
              <circle
                cx={0}
                cy={0}
                r={98}
                fill="none"
                stroke="currentColor"
                className="text-slate-200 dark:text-slate-700/70"
                strokeWidth="0.75"
                strokeDasharray="2 3"
              />

              {/* Radial tick marks every 3 hours */}
              {[0, 3, 6, 9, 12, 15, 18, 21].map((h) => {
                const rad = (h / 24) * Math.PI * 2 - Math.PI / 2;
                const x1 = Math.cos(rad) * 95;
                const y1 = Math.sin(rad) * 95;
                const x2 = Math.cos(rad) * 100;
                const y2 = Math.sin(rad) * 100;
                return (
                  <line
                    key={h}
                    x1={x1}
                    y1={y1}
                    x2={x2}
                    y2={y2}
                    stroke="currentColor"
                    className="text-slate-300 dark:text-slate-600"
                    strokeWidth={h % 6 === 0 ? '1.5' : '1'}
                  />
                );
              })}

              {/* 24 hourly arc sectors generated via D3 */}
              {buckets.map((b) => {
                const isActive = activeHour === b.hour;
                return (
                  <path
                    key={b.hour}
                    d={b.pathD}
                    fill={b.fill ?? undefined}
                    className={`cursor-pointer transition-opacity duration-150 ${
                      b.fill ? '' : 'fill-slate-100 dark:fill-slate-700/50'
                    }`}
                    opacity={activeHour !== null && isInspecting && !isActive ? 0.55 : 1}
                    stroke={isActive ? '#F59E0B' : 'none'}
                    strokeWidth={isActive ? 1.75 : 0}
                    tabIndex={0}
                    role="button"
                    aria-label={`${formatHourRange(b.hour)}: ${b.count} ${t.logsShort}`}
                    onMouseEnter={() => setHoveredHour(b.hour)}
                    onMouseLeave={() => setHoveredHour(null)}
                    onFocus={() => setHoveredHour(b.hour)}
                    onBlur={() => setHoveredHour(null)}
                    onClick={() => setPinnedHour((prev) => (prev === b.hour ? null : b.hour))}
                    onKeyDown={(e) => {
                      if (e.key === 'Enter' || e.key === ' ') {
                        e.preventDefault();
                        setPinnedHour((prev) => (prev === b.hour ? null : b.hour));
                      }
                    }}
                  />
                );
              })}

              {/* Clock hour labels */}
              {cardinalLabels.map((lbl) => (
                <text
                  key={lbl.hour}
                  x={lbl.x}
                  y={lbl.y}
                  textAnchor="middle"
                  dominantBaseline="middle"
                  className={`font-mono tabular-nums ${
                    lbl.major
                      ? 'fill-slate-600 dark:fill-slate-300 text-[9px] font-bold'
                      : 'fill-slate-400 dark:fill-slate-500 text-[7.5px]'
                  }`}
                >
                  {lbl.label}
                </text>
              ))}

              {/* Center habit readout */}
              {activeBucket && (
                <g className="pointer-events-none">
                  <text
                    x={0}
                    y={-13}
                    textAnchor="middle"
                    className="fill-slate-400 dark:fill-slate-400 text-[7.5px] font-semibold uppercase tracking-wider"
                  >
                    {isInspecting ? formatHourRange(activeBucket.hour) : t.peakHourLabel}
                  </text>
                  <text
                    x={0}
                    y={3}
                    textAnchor="middle"
                    className="fill-slate-800 dark:fill-slate-100 text-[15px] font-bold font-mono tabular-nums"
                  >
                    {isInspecting
                      ? `${activeBucket.count}x`
                      : `${formatHour(activeBucket.hour)}–${formatHour((activeBucket.hour + 1) % 24)}`}
                  </text>
                  <text
                    x={0}
                    y={18}
                    textAnchor="middle"
                    className="fill-purple-600 dark:fill-purple-300 text-[9px] font-mono tabular-nums font-semibold"
                  >
                    {activeBucket.avgScore !== null
                      ? isInspecting
                        ? `${activeBucket.avgScore}/10`
                        : `${activeBucket.count}x · ${activeBucket.avgScore}/10`
                      : t.noData}
                  </text>
                </g>
              )}
            </svg>
          </div>

          {/* Quiet footer metadata & D3 intensity legend */}
          <div className="flex items-center justify-between pt-2 border-t border-slate-100 dark:border-slate-700/60 text-[10px] text-slate-500 dark:text-slate-400">
            <span className="truncate">
              {pinnedHour !== null ? `${formatHourRange(pinnedHour)}` : t.tapHourHint}
            </span>
            <div className="flex items-center gap-1 shrink-0 font-medium">
              <span>{t.heatLess}</span>
              <span className="w-2.5 h-2.5 rounded-[3px] bg-slate-100 dark:bg-slate-700/60 border border-slate-200 dark:border-slate-600" />
              {HEAT_STOPS.map((color) => (
                <span
                  key={color}
                  className="w-2.5 h-2.5 rounded-[3px]"
                  style={{ backgroundColor: color }}
                />
              ))}
              <span>{t.heatMore}</span>
            </div>
          </div>
        </>
      )}
    </div>
  );
};

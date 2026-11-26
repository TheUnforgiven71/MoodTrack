import React, { useId, useMemo, useState } from 'react';
import * as d3 from 'd3';
import { HtmlMoodEntry, Language } from '../../../types';
import { I18N } from '../../../data/initialData';

interface MoodSpiderChartProps {
  entries: HtmlMoodEntry[];
  lang: Language;
}

type SpiderDimension = 'weekdays' | 'activity' | 'place' | 'people';

interface SpiderAxis {
  label: string;
  shortLabel: string;
  avg: number;
  count: number;
  hasData: boolean;
}

const LEVELS = [2, 4, 6, 8, 10] as const;

function getScoreColor(score: number): string {
  if (score >= 8) return '#10B981'; // Top (8-10)
  if (score >= 6) return '#3B82F6'; // Positive (6-7.9)
  if (score >= 4) return '#F59E0B'; // Neutral (4-5.9)
  return '#EF4444'; // Difficult (1-3.9)
}

function getRingColor(level: number): string {
  if (level >= 8) return '#10B981';
  if (level >= 6) return '#3B82F6';
  if (level >= 4) return '#F59E0B';
  return '#EF4444';
}

export const MoodSpiderChart: React.FC<MoodSpiderChartProps> = ({ entries, lang }) => {
  const t = I18N[lang];
  const uid = useId().replace(/:/g, '');
  const fillGradientId = `spider-score-fill-${uid}`;
  const strokeGradientId = `spider-score-stroke-${uid}`;

  const [dimension, setDimension] = useState<SpiderDimension>('weekdays');
  const [hoveredIdx, setHoveredIdx] = useState<number | null>(null);
  const [pinnedIdx, setPinnedIdx] = useState<number | null>(null);

  const axes: SpiderAxis[] = useMemo(() => {
    if (entries.length === 0) return [];

    if (dimension === 'weekdays') {
      const sums = new Array<number>(7).fill(0);
      const counts = new Array<number>(7).fill(0);
      const weekdayIndexMap = [6, 0, 1, 2, 3, 4, 5]; // Mon=0 .. Sun=6

      entries.forEach((e) => {
        const d = new Date(e.date);
        if (!Number.isNaN(d.getTime())) {
          const idx = weekdayIndexMap[d.getDay()];
          sums[idx] += e.score;
          counts[idx] += 1;
        }
      });

      return t.weekdays.map((dayName, idx) => {
        const count = counts[idx];
        const avg = count > 0 ? Number((sums[idx] / count).toFixed(1)) : 0;
        return {
          label: dayName,
          shortLabel: dayName.slice(0, 3),
          avg,
          count,
          hasData: count > 0,
        };
      });
    }

    const sums: Record<string, number> = {};
    const counts: Record<string, number> = {};
    entries.forEach((e) => {
      const raw = e[dimension]?.trim();
      if (raw) {
        sums[raw] = (sums[raw] || 0) + e.score;
        counts[raw] = (counts[raw] || 0) + 1;
      }
    });

    return Object.keys(sums)
      .map((label) => ({
        label,
        shortLabel: label.length > 10 ? `${label.slice(0, 9)}…` : label,
        avg: Number((sums[label] / counts[label]).toFixed(1)),
        count: counts[label],
        hasData: true,
      }))
      .sort((a, b) => b.count - a.count || b.avg - a.avg)
      .slice(0, 8);
  }, [entries, dimension, t.weekdays]);

  const canPlot = axes.length >= 3;
  const maxRadius = 78;

  const geometry = useMemo(() => {
    if (!canPlot) return null;
    const n = axes.length;
    const angleSlice = (Math.PI * 2) / n;
    const rScale = d3.scaleLinear().domain([0, 10]).range([0, maxRadius]);

    // Concentric web ring polygon paths
    const webRings = LEVELS.map((lvl) => {
      const r = rScale(lvl);
      const pts = d3.range(n).map((i) => {
        const angle = i * angleSlice - Math.PI / 2;
        return [Math.cos(angle) * r, Math.sin(angle) * r] as [number, number];
      });
      return {
        level: lvl,
        color: getRingColor(lvl),
        pathD: d3.line().curve(d3.curveLinearClosed)(pts) || '',
      };
    });

    // Spokes & outer label coordinates
    const spokes = axes.map((axis, i) => {
      const angle = i * angleSlice - Math.PI / 2;
      const cosA = Math.cos(angle);
      const sinA = Math.sin(angle);
      const valR = rScale(axis.avg);
      const labelR = maxRadius + 18;
      return {
        ...axis,
        index: i,
        scoreColor: getScoreColor(axis.avg),
        outerX: cosA * maxRadius,
        outerY: sinA * maxRadius,
        dotX: cosA * valR,
        dotY: sinA * valR,
        labelX: cosA * labelR,
        labelY: sinA * labelR,
        textAnchor: (Math.abs(cosA) < 0.2 ? 'middle' : cosA > 0 ? 'start' : 'end') as
          | 'middle'
          | 'start'
          | 'end',
      };
    });

    // Data polygon via d3.lineRadial (angle 0 is 12 o'clock)
    const radialLine = d3
      .lineRadial<SpiderAxis>()
      .angle((_, i) => i * angleSlice)
      .radius((d) => rScale(d.avg))
      .curve(d3.curveLinearClosed);

    const polygonPath = radialLine(axes) || '';

    return { webRings, spokes, polygonPath, rScale };
  }, [axes, canPlot]);

  const activeIdx =
    hoveredIdx !== null && hoveredIdx < axes.length
      ? hoveredIdx
      : pinnedIdx !== null && pinnedIdx < axes.length
      ? pinnedIdx
      : null;

  const bestAxis = useMemo(() => {
    const valid = axes.filter((a) => a.hasData);
    if (valid.length === 0) return null;
    return valid.reduce((best, curr) => (curr.avg > best.avg ? curr : best), valid[0]);
  }, [axes]);

  const inspectedAxis = activeIdx !== null ? axes[activeIdx] : bestAxis;

  const dimensionTabs: { id: SpiderDimension; label: string }[] = [
    { id: 'weekdays', label: t.spiderDimWeekdays },
    { id: 'activity', label: t.spiderDimActivity },
    { id: 'place', label: t.spiderDimPlace },
    { id: 'people', label: t.spiderDimPeople },
  ];

  const scoreLegend = [
    { label: '8–10', color: '#10B981' },
    { label: '6–7', color: '#3B82F6' },
    { label: '4–5', color: '#F59E0B' },
    { label: '1–3', color: '#EF4444' },
  ];

  const handleDimensionChange = (dim: SpiderDimension) => {
    setDimension(dim);
    setHoveredIdx(null);
    setPinnedIdx(null);
  };

  return (
    <div className="bg-white dark:bg-slate-800 p-4 rounded-3xl shadow-sm border border-slate-100 dark:border-slate-700/60 space-y-3">
      <div className="space-y-2">
        <div>
          <h2 className="text-xs font-semibold text-slate-500 dark:text-slate-400 uppercase tracking-wider">
            {t.spiderTitle}
          </h2>
          <p className="text-[11px] text-slate-400">{t.spiderSubtitle}</p>
        </div>

        {/* Dimension Switcher */}
        <div className="flex flex-wrap gap-1 bg-slate-100 dark:bg-slate-900 p-1 rounded-xl border border-slate-200/60 dark:border-slate-700/60 text-[11px] font-medium">
          {dimensionTabs.map((tab) => (
            <button
              key={tab.id}
              onClick={() => handleDimensionChange(tab.id)}
              className={`flex-1 px-2 py-1 rounded-lg transition-all whitespace-nowrap ${
                dimension === tab.id
                  ? 'bg-purple-700 text-white shadow-sm font-semibold'
                  : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-200'
              }`}
            >
              {tab.label}
            </button>
          ))}
        </div>
      </div>

      {entries.length === 0 ? (
        <p className="text-xs text-slate-400 py-8 text-center">{t.noData}</p>
      ) : !canPlot || !geometry ? (
        <p className="text-xs text-slate-400 py-8 text-center">{t.spiderMinAxes}</p>
      ) : (
        <>
          <div className="flex items-center justify-center py-1">
            <svg
              viewBox="-134 -116 268 232"
              className="w-full max-w-[275px] h-auto select-none overflow-visible"
              role="img"
              aria-label={t.spiderTitle}
            >
              <defs>
                {/* Score-mapped radial gradients matching the bar chart distribution palette */}
                <radialGradient
                  id={fillGradientId}
                  gradientUnits="userSpaceOnUse"
                  cx="0"
                  cy="0"
                  r={maxRadius}
                >
                  <stop offset="0%" stopColor="#EF4444" stopOpacity="0.28" />
                  <stop offset="38%" stopColor="#EF4444" stopOpacity="0.26" />
                  <stop offset="48%" stopColor="#F59E0B" stopOpacity="0.26" />
                  <stop offset="66%" stopColor="#3B82F6" stopOpacity="0.28" />
                  <stop offset="84%" stopColor="#10B981" stopOpacity="0.32" />
                  <stop offset="100%" stopColor="#10B981" stopOpacity="0.36" />
                </radialGradient>
                <radialGradient
                  id={strokeGradientId}
                  gradientUnits="userSpaceOnUse"
                  cx="0"
                  cy="0"
                  r={maxRadius}
                >
                  <stop offset="0%" stopColor="#EF4444" />
                  <stop offset="38%" stopColor="#EF4444" />
                  <stop offset="48%" stopColor="#F59E0B" />
                  <stop offset="66%" stopColor="#3B82F6" />
                  <stop offset="84%" stopColor="#10B981" />
                  <stop offset="100%" stopColor="#10B981" />
                </radialGradient>
              </defs>

              {/* Concentric spider web rings tinted by score zone */}
              {geometry.webRings.map((ring) => (
                <path
                  key={ring.level}
                  d={ring.pathD}
                  fill="none"
                  stroke={ring.color}
                  strokeOpacity={ring.level === 10 ? 0.45 : 0.28}
                  strokeWidth={ring.level === 10 ? 1.15 : 0.85}
                  strokeDasharray={ring.level < 10 ? '2 2' : undefined}
                />
              ))}

              {/* Scale ring numbers (2, 6, 10) */}
              {[2, 6, 10].map((lvl) => (
                <text
                  key={lvl}
                  x={3}
                  y={-geometry.rScale(lvl) + 3}
                  className="fill-slate-400 dark:fill-slate-500 text-[7px] font-mono tabular-nums pointer-events-none"
                >
                  {lvl}
                </text>
              ))}

              {/* Radial spokes */}
              {geometry.spokes.map((spoke) => {
                const isSelected = activeIdx === spoke.index;
                return (
                  <line
                    key={`spoke-${spoke.index}`}
                    x1={0}
                    y1={0}
                    x2={spoke.outerX}
                    y2={spoke.outerY}
                    stroke={isSelected && spoke.hasData ? spoke.scoreColor : 'currentColor'}
                    className={
                      isSelected && spoke.hasData
                        ? undefined
                        : 'text-slate-200 dark:text-slate-700'
                    }
                    strokeWidth={isSelected ? 1.5 : 0.9}
                  />
                );
              })}

              {/* Score-colored filled radar polygon */}
              <path
                d={geometry.polygonPath}
                fill={`url(#${fillGradientId})`}
                stroke={`url(#${strokeGradientId})`}
                strokeWidth={2.2}
                strokeLinejoin="round"
              />

              {/* Interactive vertex nodes & labels */}
              {geometry.spokes.map((spoke) => {
                const isActive = activeIdx === spoke.index;
                return (
                  <g
                    key={`node-${spoke.index}`}
                    className="cursor-pointer"
                    tabIndex={0}
                    role="button"
                    aria-label={`${spoke.label}: ${spoke.hasData ? `${spoke.avg}/10` : t.noData}`}
                    onMouseEnter={() => setHoveredIdx(spoke.index)}
                    onMouseLeave={() => setHoveredIdx(null)}
                    onFocus={() => setHoveredIdx(spoke.index)}
                    onBlur={() => setHoveredIdx(null)}
                    onClick={() =>
                      setPinnedIdx((prev) => (prev === spoke.index ? null : spoke.index))
                    }
                    onKeyDown={(e) => {
                      if (e.key === 'Enter' || e.key === ' ') {
                        e.preventDefault();
                        setPinnedIdx((prev) => (prev === spoke.index ? null : spoke.index));
                      }
                    }}
                  >
                    {/* Invisible enlarged tap target */}
                    <circle cx={spoke.dotX} cy={spoke.dotY} r={12} fill="transparent" />

                    {spoke.hasData ? (
                      <>
                        {isActive && (
                          <circle
                            cx={spoke.dotX}
                            cy={spoke.dotY}
                            r={6.8}
                            fill="none"
                            stroke={spoke.scoreColor}
                            strokeWidth={1.8}
                          />
                        )}
                        <circle
                          cx={spoke.dotX}
                          cy={spoke.dotY}
                          r={isActive ? 4.4 : 3.6}
                          fill={spoke.scoreColor}
                          stroke="#ffffff"
                          strokeWidth={1.4}
                        />
                      </>
                    ) : (
                      <circle
                        cx={spoke.dotX}
                        cy={spoke.dotY}
                        r={2.5}
                        className="fill-slate-300 dark:fill-slate-600"
                      />
                    )}

                    <text
                      x={spoke.labelX}
                      y={spoke.labelY}
                      textAnchor={spoke.textAnchor}
                      dominantBaseline="middle"
                      style={isActive && spoke.hasData ? { fill: spoke.scoreColor } : undefined}
                      className={`text-[8.5px] font-medium transition-colors ${
                        isActive && spoke.hasData
                          ? 'font-bold'
                          : 'fill-slate-600 dark:fill-slate-300'
                      }`}
                    >
                      {spoke.shortLabel}
                    </text>
                  </g>
                );
              })}
            </svg>
          </div>

          {/* Score Color Legend (matches Bar Diagrams) */}
          <div className="flex items-center justify-center gap-3 text-[10px] text-slate-500 dark:text-slate-400 font-mono tabular-nums">
            {scoreLegend.map((item) => (
              <span key={item.label} className="inline-flex items-center gap-1">
                <span
                  className="w-2 h-2 rounded-full shrink-0"
                  style={{ backgroundColor: item.color }}
                />
                <span>{item.label}</span>
              </span>
            ))}
          </div>

          {/* Quiet summary / selected vertex footer */}
          {inspectedAxis && (
            <div className="flex items-center justify-between pt-2 border-t border-slate-100 dark:border-slate-700/60 text-[11px] text-slate-600 dark:text-slate-300">
              <span className="font-medium truncate">
                {activeIdx !== null ? inspectedAxis.label : `${t.spiderTopAxis}: ${inspectedAxis.label}`}
              </span>
              <span
                className="font-mono tabular-nums font-semibold shrink-0"
                style={
                  inspectedAxis.hasData
                    ? { color: getScoreColor(inspectedAxis.avg) }
                    : undefined
                }
              >
                {inspectedAxis.hasData
                  ? `${inspectedAxis.avg}/10 · ${inspectedAxis.count}x`
                  : t.noData}
              </span>
            </div>
          )}
        </>
      )}
    </div>
  );
};

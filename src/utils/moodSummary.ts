import { HtmlMoodEntry, Language } from '../types';

export interface MoodSummaryResult {
  sentence: string;
  tone: 'positive' | 'balanced' | 'challenging' | 'neutral';
}

interface TagStat {
  kind: 'activity' | 'people' | 'place';
  label: string;
  avg: number;
  count: number;
}

const MS_PER_DAY = 86_400_000;

function fmt(n: number): string {
  return Number.isInteger(n) ? `${n}` : n.toFixed(1);
}

export function generate7DayMoodSummary(
  entries: HtmlMoodEntry[],
  lang: Language,
  nowMs: number = Date.now()
): MoodSummaryResult {
  const isFr = lang === 'fr';

  if (entries.length === 0) {
    return {
      tone: 'neutral',
      sentence: isFr
        ? 'Commencez à enregistrer votre humeur pour débloquer votre résumé hebdomadaire ici.'
        : 'Start logging your mood to unlock personalized weekly pattern summaries here.',
    };
  }

  const start7d = nowMs - 7 * MS_PER_DAY;
  const start14d = nowMs - 14 * MS_PER_DAY;

  const parsed = entries
    .map((e) => ({ entry: e, ts: new Date(e.date).getTime() }))
    .filter((item) => !Number.isNaN(item.ts))
    .sort((a, b) => a.ts - b.ts);

  const recent7d = parsed.filter((item) => item.ts >= start7d && item.ts <= nowMs + MS_PER_DAY);
  const prev7d = parsed.filter((item) => item.ts >= start14d && item.ts < start7d);

  if (recent7d.length === 0) {
    return {
      tone: 'neutral',
      sentence: isFr
        ? 'Aucune humeur saisie ces 7 derniers jours : ajoutez un bilan rapide pour actualiser votre tendance.'
        : 'No moods logged in the past 7 days—record a quick check-in to refresh your weekly pattern.',
    };
  }

  const toneForScore = (avg: number): MoodSummaryResult['tone'] => {
    if (avg >= 6.8) return 'positive';
    if (avg >= 4.5) return 'balanced';
    return 'challenging';
  };

  // Scenario: Single entry in the last 7 days
  if (recent7d.length === 1) {
    const only = recent7d[0].entry;
    const contextLabel = only.activity || only.place || only.people || '';
    const ctxEn = contextLabel ? ` during ${contextLabel}` : '';
    const ctxFr = contextLabel ? ` (${contextLabel})` : '';

    if (only.score >= 8) {
      return {
        tone: 'positive',
        sentence: isFr
          ? `Votre unique saisie de la semaine était lumineuse à ${only.score}/10${ctxFr} : ajoutez-en d'autres pour révéler votre rythme.`
          : `Your single check-in this week was bright at ${only.score}/10${ctxEn}—log a few more to reveal your rhythm.`,
      };
    }
    if (only.score >= 5) {
      return {
        tone: 'balanced',
        sentence: isFr
          ? `Vous avez saisi une humeur à ${only.score}/10${ctxFr} cette semaine ; quelques entrées de plus révéleront votre tendance.`
          : `You logged one mood this week at ${only.score}/10${ctxEn}; a few more entries will highlight your 7-day trend.`,
      };
    }
    return {
      tone: 'challenging',
      sentence: isFr
        ? `Votre seule saisie de la semaine était plus difficile à ${only.score}/10${ctxFr} : continuez le suivi pour repérer ce qui vous aide.`
        : `Your lone check-in this week was tough at ${only.score}/10${ctxEn}—keep tracking to spot what helps lift your days.`,
    };
  }

  const scores = recent7d.map((item) => item.entry.score);
  const avg7d = scores.reduce((sum, s) => sum + s, 0) / scores.length;
  const minScore = Math.min(...scores);
  const maxScore = Math.max(...scores);
  const spread = maxScore - minScore;

  // Scenario: 2 entries in the last 7 days
  if (recent7d.length === 2) {
    const first = scores[0];
    const second = scores[1];
    const diff = second - first;
    const tone = toneForScore(avg7d);

    if (diff >= 1.5) {
      return {
        tone,
        sentence: isFr
          ? `Sur 2 saisies cette semaine (moy. ${fmt(avg7d)}/10), votre humeur est nettement remontée de ${first} à ${second}.`
          : `Across 2 check-ins this week (avg ${fmt(avg7d)}/10), your mood climbed noticeably from ${first} to ${second}.`,
      };
    }
    if (diff <= -1.5) {
      return {
        tone,
        sentence: isFr
          ? `Sur 2 saisies cette semaine (moy. ${fmt(avg7d)}/10), votre humeur a baissé de ${first} à ${second}.`
          : `Across 2 check-ins this week (avg ${fmt(avg7d)}/10), your mood eased from ${first} down to ${second}.`,
      };
    }
    return {
      tone,
      sentence: isFr
        ? `Vos 2 saisies de la semaine sont restées stables autour de ${fmt(avg7d)}/10 : continuez pour affiner l'analyse.`
        : `Your 2 check-ins this week stayed steady around ${fmt(avg7d)}/10—a few more logs will sharpen your weekly insights.`,
    };
  }

  // 3+ entries in last 7 days
  const tone = toneForScore(avg7d);
  const variance = scores.reduce((sum, s) => sum + (s - avg7d) ** 2, 0) / scores.length;
  const stdDev = Math.sqrt(variance);

  const mid = Math.floor(recent7d.length / 2);
  const earlySlice = scores.slice(0, mid);
  const lateSlice = scores.slice(mid);
  const earlyAvg = earlySlice.reduce((a, b) => a + b, 0) / earlySlice.length;
  const lateAvg = lateSlice.reduce((a, b) => a + b, 0) / lateSlice.length;
  const trendDiff = lateAvg - earlyAvg;

  const distinctDays = new Set(
    recent7d.map((item) => {
      const d = new Date(item.ts);
      return `${d.getFullYear()}-${d.getMonth()}-${d.getDate()}`;
    })
  ).size;

  // Contextual drivers across activity, companion, and location
  const tagStats: TagStat[] = [];
  (['activity', 'people', 'place'] as const).forEach((kind) => {
    const groups: Record<string, { sum: number; count: number }> = {};
    recent7d.forEach(({ entry }) => {
      const val = entry[kind]?.trim();
      if (val) {
        if (!groups[val]) groups[val] = { sum: 0, count: 0 };
        groups[val].sum += entry.score;
        groups[val].count += 1;
      }
    });
    Object.entries(groups).forEach(([label, g]) => {
      tagStats.push({
        kind,
        label,
        avg: g.sum / g.count,
        count: g.count,
      });
    });
  });

  const bestTag = tagStats
    .filter((t) => t.avg >= avg7d + 0.45 && t.avg >= 6.5)
    .sort((a, b) => b.avg - a.avg || b.count - a.count)[0];

  const lowTag = tagStats
    .filter((t) => t.avg <= avg7d - 0.6 && t.avg <= 5.0)
    .sort((a, b) => a.avg - b.avg || b.count - a.count)[0];

  const bestClauseEn = bestTag ? `, especially around ${bestTag.label}` : '';
  const bestClauseFr = bestTag ? `, notamment autour de « ${bestTag.label} »` : '';

  // Time of day (morning 5-11 vs evening 17-23) & Weekend vs Weekday
  const morningScores: number[] = [];
  const eveningScores: number[] = [];
  const weekdayScores: number[] = [];
  const weekendScores: number[] = [];

  recent7d.forEach(({ entry, ts }) => {
    const d = new Date(ts);
    const hr = d.getHours();
    const dow = d.getDay();
    if (hr >= 5 && hr <= 11) morningScores.push(entry.score);
    if (hr >= 17 && hr <= 23) eveningScores.push(entry.score);
    if (dow === 0 || dow === 6) weekendScores.push(entry.score);
    else weekdayScores.push(entry.score);
  });

  const avgOf = (arr: number[]) =>
    arr.length > 0 ? arr.reduce((a, b) => a + b, 0) / arr.length : null;

  const morningAvg = avgOf(morningScores);
  const eveningAvg = avgOf(eveningScores);
  const weekdayAvg = avgOf(weekdayScores);
  const weekendAvg = avgOf(weekendScores);

  const prevAvg =
    prev7d.length >= 2
      ? prev7d.reduce((sum, item) => sum + item.entry.score, 0) / prev7d.length
      : null;

  // 1. Strong upward trend
  if (trendDiff >= 1.0) {
    if (avg7d >= 7.5) {
      return {
        tone: 'positive',
        sentence: isFr
          ? `Votre humeur a pris un bel élan ces 7 derniers jours, montant vers ${fmt(lateAvg)}/10${bestClauseFr}.`
          : `Your mood gained momentum over the last 7 days, rising toward ${fmt(lateAvg)}/10${bestClauseEn}.`,
      };
    }
    return {
      tone,
      sentence: isFr
        ? `Votre humeur s'est améliorée cette semaine, passant de ${fmt(earlyAvg)} à ${fmt(lateAvg)}/10${bestClauseFr}.`
        : `Your mood trended upward this week, recovering from ${fmt(earlyAvg)} to ${fmt(lateAvg)}/10${bestClauseEn}.`,
    };
  }

  // 2. Notable downward dip
  if (trendDiff <= -1.0) {
    if (avg7d >= 6.0) {
      return {
        tone,
        sentence: isFr
          ? `Après un début de semaine à ${fmt(earlyAvg)}/10, votre humeur a légèrement fléchi vers ${fmt(lateAvg)}/10${bestClauseFr}.`
          : `After a strong start around ${fmt(earlyAvg)}/10, your mood cooled slightly to ${fmt(lateAvg)}/10${bestClauseEn}.`,
      };
    }
    return {
      tone: 'challenging',
      sentence: isFr
        ? `Votre humeur a baissé sur les 7 derniers jours (moy. ${fmt(avg7d)}/10), glissant de ${fmt(earlyAvg)} à ${fmt(lateAvg)}${bestClauseFr}.`
        : `Your mood dipped across the last 7 days (avg ${fmt(avg7d)}/10), sliding from ${fmt(earlyAvg)} to ${fmt(lateAvg)}${bestClauseEn}.`,
    };
  }

  // 3. Wide swings / high variability
  if (spread >= 4 && stdDev >= 1.5) {
    if (bestTag) {
      return {
        tone,
        sentence: isFr
          ? `Votre semaine a connu de fortes variations entre ${minScore} et ${maxScore}/10, avec vos meilleurs moments lors de « ${bestTag.label} ».`
          : `Your week saw wide mood swings between ${minScore} and ${maxScore}/10, with brighter moments around ${bestTag.label}.`,
      };
    }
    return {
      tone,
      sentence: isFr
        ? `Votre humeur a beaucoup varié entre ${minScore} et ${maxScore}/10 ces 7 derniers jours (moy. ${fmt(avg7d)}/10).`
        : `Your mood fluctuated widely between ${minScore} and ${maxScore}/10 over the last 7 days (avg ${fmt(avg7d)}/10).`,
    };
  }

  // 4. Challenging overall average
  if (avg7d < 4.5) {
    if (lowTag) {
      return {
        tone: 'challenging',
        sentence: isFr
          ? `La semaine a été plus exigeante (moy. ${fmt(avg7d)}/10), notamment autour de « ${lowTag.label} » : accordez-vous des moments apaisants.`
          : `It has been a heavier week averaging ${fmt(avg7d)}/10, especially around ${lowTag.label}—lean into small restorative habits.`,
      };
    }
    return {
      tone: 'challenging',
      sentence: isFr
        ? `Ces 7 derniers jours ont été plus pesants (${fmt(avg7d)}/10 en moyenne) : prenez soin de vous et repérez ce qui vous apaise.`
        : `The past 7 days felt heavier at ${fmt(avg7d)}/10 overall—be gentle with yourself and notice small moments of relief.`,
    };
  }

  // 5. Consistently high week
  if (avg7d >= 8.0 && spread <= 2.5) {
    if (distinctDays >= 5) {
      return {
        tone: 'positive',
        sentence: isFr
          ? `Vous avez gardé un rythme très positif et régulier sur ${distinctDays} jours cette semaine (${fmt(avg7d)}/10)${bestClauseFr}.`
          : `You maintained an upbeat, steady rhythm across ${distinctDays} days this week, averaging ${fmt(avg7d)}/10${bestClauseEn}.`,
      };
    }
    return {
      tone: 'positive',
      sentence: isFr
        ? `Ces 7 derniers jours ont été régulièrement lumineux avec une moyenne de ${fmt(avg7d)}/10${bestClauseFr}.`
        : `The past 7 days were consistently bright at ${fmt(avg7d)}/10${bestClauseEn}.`,
    };
  }

  // 6. Morning vs Evening contrast
  if (morningAvg !== null && eveningAvg !== null && Math.abs(morningAvg - eveningAvg) >= 1.1) {
    if (morningAvg > eveningAvg) {
      return {
        tone,
        sentence: isFr
          ? `Ces 7 derniers jours (moy. ${fmt(avg7d)}/10), vos matinées ont été plus positives (${fmt(morningAvg)}/10) que vos soirées (${fmt(eveningAvg)}/10).`
          : `Over the last 7 days (avg ${fmt(avg7d)}/10), your mornings felt noticeably brighter (${fmt(morningAvg)}/10) than your evenings (${fmt(eveningAvg)}/10).`,
      };
    }
    return {
      tone,
      sentence: isFr
        ? `Votre humeur s'est adoucie au fil de la journée cette semaine (${fmt(eveningAvg)}/10 le soir contre ${fmt(morningAvg)}/10 le matin).`
        : `Your mood warmed up as the day went on this week, averaging ${fmt(eveningAvg)}/10 in the evening vs ${fmt(morningAvg)}/10 in the morning.`,
    };
  }

  // 7. Weekend vs Weekday contrast
  if (weekendAvg !== null && weekdayAvg !== null && Math.abs(weekendAvg - weekdayAvg) >= 1.1) {
    if (weekendAvg > weekdayAvg) {
      return {
        tone,
        sentence: isFr
          ? `Votre semaine affiche ${fmt(avg7d)}/10 en moyenne, portée par un week-end plus positif à ${fmt(weekendAvg)}/10.`
          : `Your week averaged ${fmt(avg7d)}/10 overall, with weekend check-ins lifting your mood to ${fmt(weekendAvg)}/10.`,
      };
    }
    return {
      tone,
      sentence: isFr
        ? `Votre rythme en semaine est resté solide à ${fmt(weekdayAvg)}/10, légèrement au-dessus du week-end (${fmt(weekendAvg)}/10).`
        : `Your weekday routines kept you upbeat at ${fmt(weekdayAvg)}/10, slightly above your ${fmt(weekendAvg)}/10 weekend average.`,
    };
  }

  // 8. Clear contextual driver highlight
  if (bestTag) {
    if (bestTag.kind === 'activity') {
      return {
        tone,
        sentence: isFr
          ? `Sur ${recent7d.length} saisies cette semaine (moy. ${fmt(avg7d)}/10), l'activité « ${bestTag.label} » est associée à vos meilleurs scores (${fmt(bestTag.avg)}/10).`
          : `Across ${recent7d.length} check-ins this week (avg ${fmt(avg7d)}/10), ${bestTag.label} was linked to your highest moods at ${fmt(bestTag.avg)}/10.`,
      };
    }
    if (bestTag.kind === 'people') {
      return {
        tone,
        sentence: isFr
          ? `Votre humeur sur 7 jours atteint ${fmt(avg7d)}/10 en moyenne, avec des pics à ${fmt(bestTag.avg)}/10 avec « ${bestTag.label} ».`
          : `Your 7-day mood averaged ${fmt(avg7d)}/10, peaking at ${fmt(bestTag.avg)}/10 during moments with ${bestTag.label}.`,
      };
    }
    return {
      tone,
      sentence: isFr
        ? `Cette semaine atteint ${fmt(avg7d)}/10 sur ${recent7d.length} saisies, avec « ${bestTag.label} » comme lieu le plus favorable (${fmt(bestTag.avg)}/10).`
        : `This week averaged ${fmt(avg7d)}/10 across ${recent7d.length} logs, with ${bestTag.label} standing out as your happiest setting (${fmt(bestTag.avg)}/10).`,
    };
  }

  // 9. Week-over-week comparison
  if (prevAvg !== null && Math.abs(avg7d - prevAvg) >= 0.5) {
    if (avg7d > prevAvg) {
      return {
        tone,
        sentence: isFr
          ? `Votre moyenne sur 7 jours atteint ${fmt(avg7d)}/10, en hausse par rapport aux ${fmt(prevAvg)}/10 de la semaine précédente.`
          : `Your 7-day average sits at ${fmt(avg7d)}/10, up from ${fmt(prevAvg)}/10 the week before across ${recent7d.length} check-ins.`,
      };
    }
    return {
      tone,
      sentence: isFr
        ? `Votre moyenne sur 7 jours s'établit à ${fmt(avg7d)}/10 sur ${recent7d.length} saisies, légèrement sous les ${fmt(prevAvg)}/10 de la semaine passée.`
        : `Your 7-day average settled at ${fmt(avg7d)}/10 across ${recent7d.length} entries, slightly below last week's ${fmt(prevAvg)}/10.`,
    };
  }

  // 10. Steady / balanced default fallbacks
  if (avg7d >= 6.5) {
    return {
      tone: 'positive',
      sentence: isFr
        ? `Vous avez gardé un bel équilibre positif ces 7 derniers jours avec une moyenne de ${fmt(avg7d)}/10 sur ${recent7d.length} saisies.`
        : `You kept a steady, positive balance over the last 7 days with an average of ${fmt(avg7d)}/10 across ${recent7d.length} entries.`,
    };
  }

  return {
    tone: 'balanced',
    sentence: isFr
      ? `Votre humeur est restée calme et équilibrée ces 7 derniers jours, avec ${fmt(avg7d)}/10 de moyenne sur ${recent7d.length} saisies.`
      : `Your mood remained calm and balanced over the last 7 days, averaging ${fmt(avg7d)}/10 across ${recent7d.length} check-ins.`,
  };
}

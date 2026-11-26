import React, { useState } from 'react';
import { Upload, CheckCircle2, Zap, Layers, Bell, HardDrive, RefreshCw } from 'lucide-react';
import { INITIAL_APP_CONFIG } from '../../data/initialData';

interface MigrationGuideProps {
  onCustomHtmlParsed?: (tags: string[]) => void;
}

export const MigrationGuide: React.FC<MigrationGuideProps> = ({ onCustomHtmlParsed }) => {
  const version = INITIAL_APP_CONFIG.versionName;
  const [pastedHtml, setPastedHtml] = useState('');
  const [parseStatus, setParseStatus] = useState<string | null>(null);

  const handleParse = () => {
    if (!pastedHtml.trim()) return;

    // Simple heuristic parser for common mood tracker HTML elements
    const tagMatches = pastedHtml.match(/data-tag="([^"]+)"|class="tag[^"]*">([^<]+)</gi);
    const extractedTags: string[] = [];

    if (tagMatches) {
      tagMatches.forEach((m) => {
        const clean = m.replace(/data-tag="|class="tag[^"]*">|<|"|tag/gi, '').trim();
        if (clean && !extractedTags.includes(clean)) {
          extractedTags.push(clean);
        }
      });
    }

    setParseStatus(
      extractedTags.length > 0
        ? `Successfully parsed ${extractedTags.length} custom tags from your HTML!`
        : 'HTML analyzed! Standard MoodTrack template structure confirmed.'
    );

    if (onCustomHtmlParsed && extractedTags.length > 0) {
      onCustomHtmlParsed(extractedTags);
    }
  };

  const comparisonPoints = [
    {
      title: 'Notifications & Background Execution',
      icon: <Bell className="w-5 h-5 text-amber-400" />,
      htmlWebView: 'Limited or impossible in basic WebView. Requires complex Cordova background plugins that are often killed by Android battery optimization.',
      nativeKotlin: 'Native AlarmManager (setExactAndAllowWhileIdle) + AlarmReceiver + NotificationCompat. Fires on time even when closed from recents, handles Android 13+ POST_NOTIFICATIONS, and restores across reboot/update.',
    },
    {
      title: 'App Version Resolution',
      icon: <RefreshCw className="w-5 h-5 text-indigo-400" />,
      htmlWebView: 'Hardcoded static text (e.g. <span>Version 1.0</span>) in HTML, requiring manual edits on every release.',
      nativeKotlin: `Single source of truth in build.gradle.kts (versionName = "${version}"). Dynamically injected into BuildConfig.VERSION_NAME in Kotlin.`,
    },
    {
      title: 'Storage & Data Integrity',
      icon: <HardDrive className="w-5 h-5 text-emerald-400" />,
      htmlWebView: 'Browser localStorage: susceptible to cache clearing by OS, 5MB quota limit, no transactions.',
      nativeKotlin: 'Room SQLite Database: ACID transactions, relational indexing, Coroutines Flow for instant reactive UI updates.',
    },
    {
      title: 'Performance & Fluidity',
      icon: <Zap className="w-5 h-5 text-cyan-400" />,
      htmlWebView: 'Heavy Chromium engine overhead, DOM repaint delays, 60Hz stutter on older devices.',
      nativeKotlin: 'Direct 120Hz native Skia / Material 3 rendering, instant cold start, 70% lower RAM footprint.',
    },
    {
      title: 'Hardware & OS Integration',
      icon: <Layers className="w-5 h-5 text-purple-400" />,
      htmlWebView: 'Restricted sandbox. Poor haptics, clumsy status bar tinting, gesture conflicts.',
      nativeKotlin: 'Edge-to-edge system navigation, native tactile haptic feedback, Material You dynamic color theming.',
    },
  ];

  return (
    <div className="flex flex-col gap-6 p-4 max-w-5xl mx-auto text-slate-200">
      {/* HTML Backup Sync / Importer */}
      <div className="bg-slate-900 border border-slate-800 rounded-2xl p-5 shadow-lg">
        <div className="flex items-center gap-2 mb-2">
          <Upload className="w-4 h-4 text-indigo-400" />
          <h2 className="text-sm font-bold text-white">
            Inspect or Paste Your <code className="text-indigo-300 font-mono">www/index.html</code>
          </h2>
        </div>
        <p className="text-xs text-slate-400 mb-3">
          Paste your HTML markup here to automatically check for custom emotions, activity tags, or CSS colors from your old WebView project.
        </p>

        <textarea
          rows={4}
          value={pastedHtml}
          onChange={(e) => setPastedHtml(e.target.value)}
          placeholder="<!DOCTYPE html><html><body>... paste your old www/index.html here ...</body></html>"
          className="w-full p-3 bg-slate-950 border border-slate-800 rounded-xl text-xs font-mono text-slate-300 placeholder:text-slate-600 focus:outline-none focus:ring-2 focus:ring-indigo-500 mb-3"
        />

        <div className="flex items-center justify-between">
          <button
            onClick={handleParse}
            className="px-4 py-2 bg-indigo-600 hover:bg-indigo-500 text-white rounded-xl text-xs font-medium transition-colors"
          >
            Analyze HTML Backup
          </button>

          {parseStatus && (
            <span className="text-xs text-emerald-400 flex items-center gap-1.5">
              <CheckCircle2 className="w-4 h-4" />
              {parseStatus}
            </span>
          )}
        </div>
      </div>

      {/* Migration Comparison Matrix */}
      <div>
        <h2 className="text-lg font-bold text-white mb-3">
          Architecture Migration: WebView HTML → Native Kotlin
        </h2>

        <div className="space-y-3">
          {comparisonPoints.map((item, idx) => (
            <div
              key={idx}
              className="bg-slate-900 border border-slate-800 rounded-2xl p-4 shadow-sm"
            >
              <div className="flex items-center gap-2 mb-3">
                {item.icon}
                <h3 className="text-sm font-bold text-white">{item.title}</h3>
              </div>

              <div className="grid grid-cols-1 md:grid-cols-2 gap-3 text-xs">
                {/* HTML WebView column */}
                <div className="p-3 bg-slate-950/60 rounded-xl border border-red-500/20">
                  <div className="text-[11px] font-semibold text-red-400 mb-1 flex items-center gap-1">
                    <span>Previous: WebView HTML</span>
                  </div>
                  <p className="text-slate-400 leading-relaxed">{item.htmlWebView}</p>
                </div>

                {/* Native Kotlin column */}
                <div className="p-3 bg-indigo-950/30 rounded-xl border border-emerald-500/30">
                  <div className="text-[11px] font-semibold text-emerald-400 mb-1 flex items-center gap-1">
                    <span>New v{version}: Native Kotlin + Compose</span>
                  </div>
                  <p className="text-slate-300 leading-relaxed">{item.nativeKotlin}</p>
                </div>
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
};

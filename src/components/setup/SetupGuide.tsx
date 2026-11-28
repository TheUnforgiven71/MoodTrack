import React from 'react';
import { Terminal, Download, Github, ShieldCheck } from 'lucide-react';
import { generateAndroidProjectZip, downloadBlob } from '../../utils/zipExporter';
import { INITIAL_APP_CONFIG } from '../../data/initialData';

export const SetupGuide: React.FC = () => {
  const [downloading, setDownloading] = React.useState(false);
  const version = INITIAL_APP_CONFIG.versionName;

  const handleDownload = async () => {
    setDownloading(true);
    try {
      const blob = await generateAndroidProjectZip();
      downloadBlob(blob, `MoodTrack-v${version}-Kotlin-Android.zip`);
    } finally {
      setDownloading(false);
    }
  };

  const githubSteps = [
    {
      step: '01',
      title: `Download the Public-Safe Android Package (v${version})`,
      description:
        'This package includes the full 100% offline Kotlin Jetpack Compose app (zero network permissions, allowBackup disabled), startup splash pre-warming for Room SQLite, opt-in offline Auto Backup to scoped MediaStore Downloads/MoodTrack (JSON + CSV, zero broad storage permissions), interactive header Streak & Regularity dialog, 5 dedicated Stats tabs (Radar & 24h Heatmap, Bar Charts, Calendar, 7-day Predictions, Correlations & Insights) with Weighted vs Absolute modes, History 3-entry trend arrows, bundled fonts, 18h streak-risk & weekly backup reminders, Privacy Policy, bilingual README.md, CHANGELOG.md, and release-only GitHub workflow—with NO private keystore or hardcoded passwords inside.',
      action: (
        <button
          onClick={handleDownload}
          disabled={downloading}
          className="mt-2 px-4 py-2 bg-purple-600 hover:bg-purple-500 text-white rounded-xl text-xs font-semibold flex items-center gap-1.5 transition-colors shadow-sm disabled:opacity-50"
        >
          <Download className="w-3.5 h-3.5" />
          <span>{downloading ? 'Preparing Package...' : `Download MoodTrack v${version} Package (.zip)`}</span>
        </button>
      ),
    },
    {
      step: '02',
      title: 'Add Your Signing Key to GitHub Repository Secrets (Keep Updates Working)',
      description:
        'To sign public Release APKs so users can update cleanly over previous installs, add these 4 secrets under GitHub -> Settings -> Secrets and variables -> Actions -> Repository secrets (NOT Environment secrets):',
      action: (
        <div className="mt-2 p-3 bg-slate-950 rounded-xl border border-slate-800 text-[11px] font-mono text-slate-300 space-y-1">
          <div className="text-emerald-400 flex items-center gap-1.5 font-sans font-semibold mb-1">
            <ShieldCheck className="w-3.5 h-3.5" />
            <span>Required Repository Secrets:</span>
          </div>
          <div>ANDROID_KEYSTORE_BASE64 = &lt;base64 -w0 moodtrack-signing.p12&gt;</div>
          <div>KEYSTORE_PASSWORD = &lt;your keystore password&gt;</div>
          <div>KEY_ALIAS = &lt;your key alias&gt;</div>
          <div>KEY_PASSWORD = &lt;your key password&gt;</div>
        </div>
      ),
    },
    {
      step: '03',
      title: 'Push Cleanly to Your Public GitHub Repository',
      description:
        'Unzip the package on your computer, open your terminal inside the unzipped folder, and push to your repository (signing keystores remain ignored by .gitignore):',
      code: `# 1. Initialize or update Git repository
git init
git add .
git commit -m "feat: MoodTrack v${version} release"

# 2. Push main branch
git branch -M main
git remote add origin https://github.com/TheUnforgiven71/MoodTrack.git
git push -u origin main`,
    },
    {
      step: '04',
      title: 'Release-Only GitHub Workflow & Named APK (MoodTrack_<version>.apk)',
      description:
        'MoodTrack uses only .github/workflows/release.yml. When triggered by a version tag or manually via Actions -> "Run workflow", it builds only the optimized Release APK from source (no debug APK built or released publicly) and publishes it as MoodTrack_<version>.apk.',
      code: `# Option A: Push a version tag from terminal
git tag v${version}
git push origin v${version}

# Option B: On GitHub -> Actions -> "Publish GitHub Release (MoodTrack)" -> Run workflow
# Output asset: MoodTrack_v${version}.apk
# Releases page: https://github.com/TheUnforgiven71/MoodTrack/releases`,
    },
  ];

  const localSteps = [
    {
      step: 'A',
      title: 'Local Build via Command Line (Terminal)',
      description: 'You can also compile the Release APK locally from source (with Gradle 9.9.2+):',
      code: 'gradle assembleRelease\n# Output: app/build/outputs/apk/release/',
    },
    {
      step: 'B',
      title: 'Open in Android Studio (Optional)',
      description:
        'If you want visual layout editing or emulator debugging, open Android Studio, choose "Open..." and select the unzipped project folder. Press the green Run (▶) button to install on your connected device.',
    },
  ];

  return (
    <div className="flex flex-col gap-6 p-4 max-w-4xl mx-auto text-slate-200">
      <div>
        <h1 className="text-xl font-bold tracking-tight text-white flex items-center gap-2">
          <Github className="w-6 h-6 text-purple-400" />
          <span>Automated GitHub Release CI/CD</span>
        </h1>
        <p className="text-xs text-slate-400 mt-1">
          Build from source and automatically publish signed MoodTrack_&lt;version&gt;.apk releases via GitHub Actions
        </p>
      </div>

      {/* Primary GitHub CI/CD Steps */}
      <div className="space-y-4">
        {githubSteps.map((s) => (
          <div
            key={s.step}
            className="p-5 bg-slate-900 border border-slate-800 rounded-2xl shadow-sm"
          >
            <div className="flex items-start gap-4">
              <span className="font-mono text-xl font-extrabold text-purple-500">
                {s.step}
              </span>
              <div className="flex-1">
                <h3 className="text-sm font-bold text-white mb-1.5">{s.title}</h3>
                <p className="text-xs text-slate-400 leading-relaxed">{s.description}</p>

                {s.action && <div className="mt-2">{s.action}</div>}

                {s.code && (
                  <div className="mt-3 p-3 bg-slate-950 rounded-xl font-mono text-xs text-emerald-400 border border-slate-800 overflow-x-auto">
                    <pre className="whitespace-pre">{s.code}</pre>
                  </div>
                )}
              </div>
            </div>
          </div>
        ))}
      </div>

      {/* Alternative Local Build Section */}
      <div className="mt-4 pt-4 border-t border-slate-800">
        <h2 className="text-sm font-bold text-white mb-3 flex items-center gap-2">
          <Terminal className="w-4 h-4 text-purple-400" />
          <span>Alternative: Building Locally</span>
        </h2>
        <div className="space-y-3">
          {localSteps.map((s) => (
            <div
              key={s.step}
              className="p-4 bg-slate-900/60 border border-slate-800/80 rounded-xl"
            >
              <h3 className="text-xs font-bold text-slate-200 mb-1">
                {s.step}. {s.title}
              </h3>
              <p className="text-xs text-slate-400 mb-2">{s.description}</p>
              {s.code && (
                <div className="p-2.5 bg-slate-950 rounded-lg font-mono text-xs text-purple-300 border border-slate-800">
                  <pre className="whitespace-pre">{s.code}</pre>
                </div>
              )}
            </div>
          ))}
        </div>
      </div>
    </div>
  );
};

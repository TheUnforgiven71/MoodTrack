import React from 'react';
import { Terminal, Download, Check, Github, KeyRound, Copy, ShieldCheck } from 'lucide-react';
import {
  generateAndroidProjectZip,
  downloadBlob,
  getSigningKeystoreBlob,
  getSigningKeystoreBase64,
} from '../../utils/zipExporter';

export const SetupGuide: React.FC = () => {
  const [downloading, setDownloading] = React.useState(false);
  const [copiedBase64, setCopiedBase64] = React.useState(false);
  const [downloadingKeystore, setDownloadingKeystore] = React.useState(false);

  const handleDownload = async () => {
    setDownloading(true);
    try {
      const blob = await generateAndroidProjectZip();
      downloadBlob(blob, 'MoodTrack-v1.0.5-Kotlin-Android.zip');
    } finally {
      setDownloading(false);
    }
  };

  const handleCopyKeystoreBase64 = async () => {
    const b64 = await getSigningKeystoreBase64();
    if (!b64) return;
    await navigator.clipboard.writeText(b64);
    setCopiedBase64(true);
    setTimeout(() => setCopiedBase64(false), 2500);
  };

  const handleDownloadKeystore = async () => {
    setDownloadingKeystore(true);
    try {
      const blob = await getSigningKeystoreBlob();
      if (blob) downloadBlob(blob, 'moodtrack-signing.p12');
    } finally {
      setDownloadingKeystore(false);
    }
  };

  const githubSteps = [
    {
      step: '01',
      title: 'Download the Public-Safe Android Package (v1.0.5)',
      description:
        'This package includes the full Kotlin Jetpack Compose app, Room SQLite database, privacy-aware AlarmManager notifications, bilingual English/French README.md, Gradle wrappers, and GitHub workflows—with NO private keystore or hardcoded passwords inside.',
      action: (
        <button
          onClick={handleDownload}
          disabled={downloading}
          className="mt-2 px-4 py-2 bg-purple-600 hover:bg-purple-500 text-white rounded-xl text-xs font-semibold flex items-center gap-1.5 transition-colors shadow-sm disabled:opacity-50"
        >
          <Download className="w-3.5 h-3.5" />
          <span>{downloading ? 'Preparing Package...' : 'Download MoodTrack v1.0.5 Package (.zip)'}</span>
        </button>
      ),
    },
    {
      step: '02',
      title: 'Add Your Signing Key to GitHub Repository Secrets (Keep Updates Working)',
      description:
        'Before building a signed Release APK on GitHub, add these 4 secrets under GitHub -> Settings -> Secrets and variables -> Actions -> Repository secrets (NOT Environment secrets): ANDROID_KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS, and KEY_PASSWORD.',
      action: (
        <div className="mt-2 space-y-2">
          <div className="flex flex-wrap gap-2">
            <button
              onClick={handleCopyKeystoreBase64}
              className="px-3.5 py-2 bg-emerald-600 hover:bg-emerald-500 text-white rounded-xl text-xs font-semibold flex items-center gap-1.5 transition-colors shadow-sm"
            >
              {copiedBase64 ? <Check className="w-3.5 h-3.5" /> : <Copy className="w-3.5 h-3.5" />}
              <span>{copiedBase64 ? 'Copied ANDROID_KEYSTORE_BASE64!' : 'Copy Keystore Base64'}</span>
            </button>
            <button
              onClick={handleDownloadKeystore}
              disabled={downloadingKeystore}
              className="px-3.5 py-2 bg-slate-800 hover:bg-slate-700 text-slate-200 border border-slate-700 rounded-xl text-xs font-semibold flex items-center gap-1.5 transition-colors"
            >
              <KeyRound className="w-3.5 h-3.5 text-amber-400" />
              <span>{downloadingKeystore ? 'Downloading...' : 'Backup moodtrack-signing.p12'}</span>
            </button>
          </div>
          <div className="p-2.5 bg-slate-950 rounded-xl border border-slate-800 text-[11px] font-mono text-slate-300 space-y-0.5">
            <div className="text-emerald-400 flex items-center gap-1.5 font-sans font-semibold mb-1">
              <ShieldCheck className="w-3.5 h-3.5" />
              <span>Repository Secrets Values (for existing updatable key):</span>
            </div>
            <div>ANDROID_KEYSTORE_BASE64 = &lt;use &quot;Copy Keystore Base64&quot; button&gt;</div>
            <div>KEYSTORE_PASSWORD = moodtrack2026</div>
            <div>KEY_ALIAS = moodtrack</div>
            <div>KEY_PASSWORD = moodtrack2026</div>
          </div>
        </div>
      ),
    },
    {
      step: '03',
      title: 'Extract & Push Cleanly to Your Public GitHub Repository',
      description:
        'Unzip the package on your computer, open your terminal inside the unzipped folder, and push a clean initial commit to your repository (wipe old history or use a fresh repo before making it public):',
      code: `# 1. Initialize clean Git repository
git init

# 2. Stage all files (keystores are ignored by .gitignore)
git add .
git commit -m "feat: MoodTrack v1.0.5 public release (com.moodtrack.app)"

# 3. Push clean main branch
git branch -M main
git remote add origin https://github.com/TheUnforgiven71/MoodTrack.git
git push -u origin main --force`,
    },
    {
      step: '04',
      title: 'GitHub Actions Automatically Compiles Your Signed APK',
      description:
        'Pushing triggers .github/workflows/build-apk.yml on Ubuntu 24.04. It temporarily restores your .p12 from Repository Secrets inside the runner, compiles Debug and Release APKs, and uploads them under Actions -> Artifacts.',
    },
    {
      step: '05',
      title: 'Publish Your Official GitHub Release (v1.0.5)',
      description:
        'To publish a public GitHub Release with the signed Debug & Release APKs attached, either push the v1.0.5 tag OR run "Publish GitHub Release (v1.0.5)" directly from the GitHub Actions tab ("Run workflow").',
      code: `# Option A: Push a version tag from terminal
git tag v1.0.5
git push origin v1.0.5

# Option B: On GitHub -> Actions -> "Publish GitHub Release (v1.0.5)" -> Run workflow
# Releases page: https://github.com/TheUnforgiven71/MoodTrack/releases`,
    },
  ];

  const localSteps = [
    {
      step: 'A',
      title: 'Local Build via Command Line (Terminal)',
      description: 'You can also build the APK locally without Android Studio:',
      code: 'chmod +x gradlew\n./gradlew assembleDebug\n# Output: app/build/outputs/apk/debug/app-debug.apk',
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
          <span>Automated GitHub CI/CD Build &amp; Deployment</span>
        </h1>
        <p className="text-xs text-slate-400 mt-1">
          How to automatically compile and generate ready-to-install Android APKs using GitHub Actions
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

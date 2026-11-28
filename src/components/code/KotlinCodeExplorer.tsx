import React, { useState } from 'react';
import { ANDROID_PROJECT_FILES } from '../../data/androidProjectFiles';
import { INITIAL_APP_CONFIG } from '../../data/initialData';
import { Copy, Check, Download, FileCode, Folder, FolderOpen, Code2, Sparkles, ShieldCheck } from 'lucide-react';
import { generateAndroidProjectZip, downloadBlob } from '../../utils/zipExporter';

interface KotlinCodeExplorerProps {
  initialFile?: string;
}

export const KotlinCodeExplorer: React.FC<KotlinCodeExplorerProps> = ({ initialFile }) => {
  const [selectedPath, setSelectedPath] = useState<string>(
    initialFile || 'app/src/main/java/com/moodtrack/app/ui/screens/SettingsScreen.kt'
  );
  const [copied, setCopied] = useState(false);
  const [isExporting, setIsExporting] = useState(false);

  const selectedFile =
    ANDROID_PROJECT_FILES.find((f) => f.path === selectedPath) || ANDROID_PROJECT_FILES[0];

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(selectedFile.content);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch {
      // clipboard fallback
    }
  };

  const handleDownloadZip = async () => {
    setIsExporting(true);
    try {
      const blob = await generateAndroidProjectZip();
      downloadBlob(blob, `MoodTrack-v${INITIAL_APP_CONFIG.versionName}-Kotlin-Android.zip`);
    } finally {
      setIsExporting(false);
    }
  };

  // Group files by category
  const categories: { key: string; label: string; icon: React.ReactNode }[] = [
    { key: 'ci', label: 'GitHub Actions CI/CD', icon: <Sparkles className="w-4 h-4 text-amber-400" /> },
    { key: 'ui', label: 'Jetpack Compose UI', icon: <Sparkles className="w-4 h-4 text-indigo-400" /> },
    { key: 'notifications', label: 'AlarmManager Notifications', icon: <ShieldCheck className="w-4 h-4 text-purple-400" /> },
    { key: 'data', label: 'Room SQLite Database', icon: <Folder className="w-4 h-4 text-emerald-400" /> },
    { key: 'app', label: 'Application & Activity', icon: <FileCode className="w-4 h-4 text-blue-400" /> },
    { key: 'manifest', label: 'Manifest & Permissions', icon: <FileCode className="w-4 h-4 text-pink-400" /> },
    { key: 'config', label: 'Gradle & Build Config', icon: <Code2 className="w-4 h-4 text-cyan-400" /> },
    { key: 'res', label: 'Android Resources', icon: <FolderOpen className="w-4 h-4 text-slate-400" /> },
  ];

  return (
    <div className="flex flex-col h-full bg-slate-900 border border-slate-800 rounded-2xl overflow-hidden shadow-xl">
      {/* Top Action Bar */}
      <div className="flex flex-wrap items-center justify-between gap-3 px-4 py-3 bg-slate-950/80 border-b border-slate-800">
        <div className="flex items-center gap-2">
          <div className="w-7 h-7 rounded-lg bg-indigo-500/20 text-indigo-400 flex items-center justify-center">
            <Code2 className="w-4 h-4" />
          </div>
          <div>
            <span className="text-xs font-bold text-white tracking-wide">
              Android Studio Project Codebase
            </span>
            <div className="text-[11px] text-slate-400 flex items-center gap-1.5">
              <span>Kotlin 2.4</span>
              <span>·</span>
              <span>Jetpack Compose</span>
              <span>·</span>
              <span className="text-amber-400">Version {INITIAL_APP_CONFIG.versionName}</span>
            </div>
          </div>
        </div>

        <div className="flex items-center gap-2">
          <button
            onClick={handleCopy}
            className="px-3 py-1.5 bg-slate-800 hover:bg-slate-700 text-slate-200 rounded-lg text-xs font-medium flex items-center gap-1.5 transition-colors border border-slate-700"
          >
            {copied ? (
              <>
                <Check className="w-3.5 h-3.5 text-emerald-400" />
                <span className="text-emerald-400">Copied</span>
              </>
            ) : (
              <>
                <Copy className="w-3.5 h-3.5 text-slate-400" />
                <span>Copy File</span>
              </>
            )}
          </button>

          <button
            onClick={handleDownloadZip}
            disabled={isExporting}
            className="px-3.5 py-1.5 bg-indigo-600 hover:bg-indigo-500 text-white rounded-lg text-xs font-medium flex items-center gap-1.5 transition-all shadow-sm active:scale-95 disabled:opacity-50"
          >
            <Download className="w-3.5 h-3.5" />
            <span>{isExporting ? 'Generating ZIP...' : 'Download Project (.zip)'}</span>
          </button>
        </div>
      </div>

      {/* Main Workspace Split: File Tree on left, Code editor on right */}
      <div className="flex flex-col md:flex-row flex-1 min-h-[580px]">
        {/* Left Sidebar: File Tree */}
        <div className="w-full md:w-72 bg-slate-950/50 border-r border-slate-800 p-3 overflow-y-auto">
          <div className="text-[11px] font-semibold text-slate-400 uppercase tracking-wider mb-2 px-2">
            Project Navigator
          </div>

          <div className="space-y-4">
            {categories.map((cat) => {
              const files = ANDROID_PROJECT_FILES.filter((f) => f.category === cat.key);
              if (files.length === 0) return null;

              return (
                <div key={cat.key}>
                  <div className="flex items-center gap-1.5 text-xs font-medium text-slate-400 px-2 mb-1">
                    {cat.icon}
                    <span>{cat.label}</span>
                  </div>

                  <div className="space-y-0.5">
                    {files.map((file) => {
                      const isSelected = selectedPath === file.path;
                      return (
                        <button
                          key={file.path}
                          onClick={() => setSelectedPath(file.path)}
                          className={`w-full text-left px-2.5 py-1.5 rounded-lg text-xs font-mono transition-colors flex items-center justify-between ${
                            isSelected
                              ? 'bg-indigo-600/20 text-indigo-300 font-semibold border-l-2 border-indigo-500'
                              : 'text-slate-400 hover:text-slate-200 hover:bg-slate-800/40'
                          }`}
                        >
                          <span className="truncate">{file.name}</span>
                          {file.path.includes('SettingsScreen') && (
                            <span className="text-[9px] px-1 py-0.2 bg-indigo-500/30 text-indigo-300 rounded">
                              v{INITIAL_APP_CONFIG.versionName}
                            </span>
                          )}
                        </button>
                      );
                    })}
                  </div>
                </div>
              );
            })}
          </div>
        </div>

        {/* Right Area: Code Display */}
        <div className="flex-1 flex flex-col bg-slate-900/90 overflow-hidden">
          {/* File Meta Header */}
          <div className="px-4 py-2.5 bg-slate-950/40 border-b border-slate-800 flex items-center justify-between text-xs">
            <div className="flex items-center gap-2">
              <span className="font-mono text-slate-200 font-medium">
                {selectedFile.path}
              </span>
              <span className="text-slate-500">·</span>
              <span className="text-slate-400 text-[11px]">
                {selectedFile.description}
              </span>
            </div>
          </div>

          {/* Special Banner for Dynamic Versioning if on SettingsScreen or build.gradle */}
          {selectedFile.path.includes('SettingsScreen') && (
            <div className="px-4 py-2 bg-indigo-950/40 border-b border-indigo-900/50 flex items-center gap-2 text-xs text-indigo-300">
              <Sparkles className="w-4 h-4 text-indigo-400 shrink-0" />
              <span>
                <strong>Dynamic Versioning In Action:</strong> Notice how <code className="bg-indigo-900/60 px-1 py-0.5 rounded text-[11px] font-mono">BuildConfig.VERSION_NAME</code> is bound to the UI text element, dynamically mirroring Gradle version {INITIAL_APP_CONFIG.versionName}!
              </span>
            </div>
          )}

          {/* Syntax Code Viewer */}
          <div className="flex-1 overflow-auto p-4 font-mono text-xs leading-relaxed text-slate-300 bg-slate-950/60 select-text">
            <pre className="whitespace-pre">
              <code>{selectedFile.content}</code>
            </pre>
          </div>
        </div>
      </div>
    </div>
  );
};

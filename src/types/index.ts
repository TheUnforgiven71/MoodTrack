export type Language = 'fr' | 'en';
export type LanguagePreference = 'system' | 'fr' | 'en';
export type ThemeMode = 'system' | 'light' | 'dark';

export interface MoodOption {
  score: number; // 1 to 10
  emoji: string;
  label: string;
}

export interface TagOption {
  id: string;
  label: string;
  icon: string;
}

export interface MoodEntry {
  id: number;
  date: string; // ISO string
  score: number; // 1 to 10
  place?: string;
  people?: string;
  activity?: string;
  note?: string;
}

export interface NotificationSettings {
  enabled: boolean;
  times: string[]; // e.g. ["09:00", "20:00"]
  streakAlerts: boolean;
  weeklyBackupAlerts: boolean;
  soundEnabled: boolean;
  vibrateEnabled: boolean;
}

export interface AutoBackupSettings {
  enabled: boolean;
  lastBackupAt: string | null;
  lastDataModifiedAt: string | null;
}

export interface AppMetadataConfig {
  appName: string;
  packageName: string;
  versionName: string; // "1.1.0"
  versionCode: number; // 11
  buildType: 'debug' | 'release';
  author: string;
  minSdk: number;
  targetSdk: number;
  compileSdk: number;
  lastUpdated: string;
}

export interface SimulatedNotification {
  id: string;
  title: string;
  body: string;
  timestamp: string;
  channelId: string;
  isHeadsUp: boolean;
  actions: {
    label: string;
    actionId: string;
  }[];
}

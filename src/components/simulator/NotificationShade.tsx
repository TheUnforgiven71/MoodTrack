import React from 'react';
import { SimulatedNotification } from '../../types';
import { X } from 'lucide-react';

interface NotificationShadeProps {
  notification: SimulatedNotification | null;
  onDismiss: () => void;
  onActionClick: (actionId: string) => void;
}

export const NotificationShade: React.FC<NotificationShadeProps> = ({
  notification,
  onDismiss,
  onActionClick,
}) => {
  if (!notification) return null;

  return (
    <div
      role="status"
      aria-live="polite"
      className="fixed top-16 left-1/2 -translate-x-1/2 w-[calc(100%-1.5rem)] max-w-md z-50 moodtrack-notif-enter"
    >
      <div
        onClick={() => onActionClick('log_now')}
        className="bg-[#1D1B20]/95 dark:bg-[#1E293B]/95 backdrop-blur-md text-white rounded-3xl p-3.5 shadow-2xl border border-[#49454F]/40 dark:border-slate-700/80 ring-1 ring-white/10 cursor-pointer"
      >
        {/* Header row */}
        <div className="flex items-center justify-between mb-1.5 gap-2">
          <div className="flex items-center gap-2 min-w-0">
            <img
              src="/android-res/drawable/app_icon.png"
              alt="MoodTrack"
              className="w-5 h-5 rounded-md object-cover shrink-0"
            />
            <span className="text-xs font-semibold text-slate-100 truncate">
              MoodTrack
            </span>
            <span className="text-[11px] text-slate-400 shrink-0">· {notification.timestamp}</span>
          </div>

          <button
            type="button"
            aria-label="Dismiss notification"
            onClick={(e) => {
              e.stopPropagation();
              onDismiss();
            }}
            className="min-w-[36px] min-h-[36px] -mr-1.5 -mt-1 flex items-center justify-center text-slate-400 hover:text-white rounded-full transition-colors"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Notification Body */}
        <div>
          <h4 className="text-xs font-bold text-white mb-0.5">
            {notification.title}
          </h4>
          <p className="text-xs text-slate-300 leading-snug">
            {notification.body}
          </p>
        </div>
      </div>
    </div>
  );
};

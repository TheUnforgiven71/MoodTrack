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
    <div className="absolute top-8 left-3 right-3 z-50 animate-in fade-in slide-in-from-top-6 duration-300">
      <div
        onClick={() => onActionClick('log_now')}
        className="bg-slate-900/95 dark:bg-slate-800/95 backdrop-blur-md text-white rounded-2xl p-3.5 shadow-2xl border border-slate-700/60 ring-1 ring-white/10 cursor-pointer"
      >
        {/* Header row */}
        <div className="flex items-center justify-between mb-1.5">
          <div className="flex items-center gap-1.5">
            <div className="w-4 h-4 rounded-full bg-emerald-500 flex items-center justify-center text-[10px] text-white">
              🌿
            </div>
            <span className="text-[11px] font-semibold text-slate-200">
              MoodTrack
            </span>
            <span className="text-[10px] text-slate-400">· now</span>
          </div>

          <button
            onClick={(e) => {
              e.stopPropagation();
              onDismiss();
            }}
            className="p-1 text-slate-400 hover:text-white rounded-full transition-colors"
          >
            <X className="w-3.5 h-3.5" />
          </button>
        </div>

        {/* Notification Body */}
        <div>
          <h4 className="text-xs font-bold text-white mb-0.5">
            {notification.title}
          </h4>
          <p className="text-[11px] text-slate-300 leading-snug">
            {notification.body}
          </p>
        </div>
      </div>
    </div>
  );
};

import { AlertCircle, CheckCircle2, Info } from 'lucide-react';

const VARIANTS = {
  error: { box: 'bg-rose-50 border-rose-200 text-rose-800', Icon: AlertCircle },
  success: { box: 'bg-emerald-50 border-emerald-200 text-emerald-800', Icon: CheckCircle2 },
  info: { box: 'bg-blue-50 border-blue-200 text-blue-800', Icon: Info },
};

export default function AlertBanner({ variant = 'info', message, onDismiss }) {
  if (!message) return null;
  const { box, Icon } = VARIANTS[variant] || VARIANTS.info;
  return (
    <div className={`flex items-start justify-between gap-3 rounded-xl border px-4 py-3 text-sm ${box}`}>
      <div className="flex items-start gap-2.5">
        <Icon className="w-4 h-4 mt-0.5 shrink-0" />
        <span>{message}</span>
      </div>
      {onDismiss && (
        <button
          type="button"
          onClick={onDismiss}
          className="text-xs font-medium underline opacity-75 hover:opacity-100"
        >
          Dismiss
        </button>
      )}
    </div>
  );
}

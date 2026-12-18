const STYLES = {
  AVAILABLE: 'bg-emerald-50 text-emerald-700 ring-emerald-200',
  APPROVED: 'bg-blue-50 text-blue-700 ring-blue-200',
  ACTIVE: 'bg-indigo-50 text-indigo-700 ring-indigo-200',
  COMPLETED: 'bg-emerald-50 text-emerald-700 ring-emerald-200',
  PENDING: 'bg-amber-50 text-amber-700 ring-amber-200',
  REPORTED: 'bg-amber-50 text-amber-700 ring-amber-200',
  IN_PROGRESS: 'bg-sky-50 text-sky-700 ring-sky-200',
  MAINTENANCE: 'bg-orange-50 text-orange-700 ring-orange-200',
  OVERDUE: 'bg-rose-50 text-rose-700 ring-rose-200',
  REJECTED: 'bg-rose-50 text-rose-700 ring-rose-200',
  CANCELLED: 'bg-slate-100 text-slate-600 ring-slate-200',
  RETIRED: 'bg-slate-100 text-slate-600 ring-slate-300',
  INACTIVE: 'bg-rose-50 text-rose-700 ring-rose-200',
};

export default function StatusBadge({ status }) {
  const key = String(status || '').toUpperCase();
  const cls = STYLES[key] || 'bg-slate-100 text-slate-700 ring-slate-200';
  return (
    <span className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold ring-1 ring-inset ${cls}`}>
      {key.replaceAll('_', ' ') || 'UNKNOWN'}
    </span>
  );
}

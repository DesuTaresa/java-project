export default function PlaceholderPage({ title, phase }) {
  return (
    <div className="rounded-2xl bg-white border border-slate-200 p-8 shadow-sm">
      <p className="text-xs font-semibold uppercase tracking-wider text-brand-600 mb-1">
        Scheduled for {phase}
      </p>
      <h1 className="text-xl font-bold text-slate-900">{title}</h1>
      <p className="mt-2 text-sm text-slate-500">
        Layout, routing, and API service module are wired and ready. This view will be implemented in {phase}.
      </p>
    </div>
  );
}

import { useEffect, useState } from 'react';
import { Plus } from 'lucide-react';
import { rentalService } from '../../services/rentalService';
import { vehicleService } from '../../services/vehicleService';
import { extractErrorMessage } from '../../services/api';
import { formatCurrency, formatDate, todayIso } from '../../utils/formatters';
import LoadingSpinner from '../../components/LoadingSpinner';
import AlertBanner from '../../components/AlertBanner';
import StatusBadge from '../../components/StatusBadge';
import EmptyState from '../../components/EmptyState';
import Modal from '../../components/Modal';
import FormField, { inputClass } from '../../components/FormField';

export default function StaffMaintenancePage() {
  const [logs, setLogs] = useState([]);
  const [vehicles, setVehicles] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const [modalOpen, setModalOpen] = useState(false);
  const [vehicleId, setVehicleId] = useState('');
  const [description, setDescription] = useState('');
  const [startDate, setStartDate] = useState(todayIso());
  const [endDate, setEndDate] = useState('');
  const [cost, setCost] = useState('0');
  const [saving, setSaving] = useState(false);

  const load = async () => {
    setLoading(true);
    try {
      const [mLogs, fleet] = await Promise.all([
        rentalService.listMaintenance(),
        vehicleService.listVehicles({ status: 'ALL' }),
      ]);
      setLogs(mLogs);
      const activeFleet = fleet.filter((v) => v.status !== 'RETIRED');
      setVehicles(activeFleet);
      if (activeFleet.length && !vehicleId) setVehicleId(String(activeFleet[0].id));
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load maintenance logs'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    setSuccess('');
    try {
      await rentalService.reportMaintenance({
        vehicleId: Number(vehicleId),
        description: description.trim(),
        startDate,
        endDate: endDate || null,
        cost: Number(cost || 0),
      });
      setSuccess('Maintenance issue logged and vehicle marked MAINTENANCE.');
      setModalOpen(false);
      setDescription('');
      setEndDate('');
      setCost('0');
      await load();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to report maintenance'));
    } finally {
      setSaving(false);
    }
  };

  if (loading) return <LoadingSpinner label="Loading maintenance logs…" />;

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Vehicle Maintenance</h1>
          <p className="text-sm text-slate-500">Report damage or schedule service (marks vehicle unavailable)</p>
        </div>
        <button
          onClick={() => setModalOpen(true)}
          className="inline-flex items-center gap-2 rounded-lg bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700 transition"
        >
          <Plus className="w-4 h-4" />
          Report Issue
        </button>
      </div>

      <AlertBanner variant="error" message={error} onDismiss={() => setError('')} />
      <AlertBanner variant="success" message={success} onDismiss={() => setSuccess('')} />

      {logs.length === 0 ? (
        <EmptyState title="No maintenance issues logged" />
      ) : (
        <div className="rounded-2xl bg-white border border-slate-200 shadow-sm overflow-x-auto">
          <table className="w-full text-sm text-left">
            <thead className="bg-slate-50 text-xs uppercase text-slate-500 border-b border-slate-200">
              <tr>
                <th className="px-4 py-3">#</th>
                <th className="px-4 py-3">Vehicle</th>
                <th className="px-4 py-3">Issue Description</th>
                <th className="px-4 py-3">Dates</th>
                <th className="px-4 py-3">Cost</th>
                <th className="px-4 py-3">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {logs.map((m) => (
                <tr key={m.id} className="hover:bg-slate-50/70">
                  <td className="px-4 py-3 font-mono text-xs text-slate-500">#{m.id}</td>
                  <td className="px-4 py-3">
                    <p className="font-semibold text-slate-900">{m.vehicleName}</p>
                    <p className="text-xs font-mono text-slate-500">{m.licensePlate}</p>
                  </td>
                  <td className="px-4 py-3 text-slate-700 max-w-sm">{m.description}</td>
                  <td className="px-4 py-3 text-xs text-slate-600">
                    {formatDate(m.startDate)} → {m.endDate ? formatDate(m.endDate) : 'TBD'}
                  </td>
                  <td className="px-4 py-3 font-semibold text-slate-900">{formatCurrency(m.cost)}</td>
                  <td className="px-4 py-3"><StatusBadge status={m.status} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <Modal open={modalOpen} title="Report Damage or Maintenance" onClose={() => setModalOpen(false)}>
        <form onSubmit={handleSubmit} className="space-y-4">
          <FormField label="Vehicle" required>
            <select value={vehicleId} onChange={(e) => setVehicleId(e.target.value)} className={inputClass(false)}>
              {vehicles.map((v) => (
                <option key={v.id} value={v.id}>
                  {v.year} {v.make} {v.model} ({v.licensePlate}) — {v.status}
                </option>
              ))}
            </select>
          </FormField>
          <FormField label="Description" required>
            <textarea
              rows={3}
              required
              maxLength={500}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Describe the damage or service needed"
              className={inputClass(false)}
            />
          </FormField>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <FormField label="Start Date" required>
              <input type="date" required value={startDate} onChange={(e) => setStartDate(e.target.value)} className={inputClass(false)} />
            </FormField>
            <FormField label="Expected End Date">
              <input type="date" min={startDate} value={endDate} onChange={(e) => setEndDate(e.target.value)} className={inputClass(false)} />
            </FormField>
          </div>
          <FormField label="Estimated Cost ($)">
            <input type="number" min="0" step="0.01" value={cost} onChange={(e) => setCost(e.target.value)} className={inputClass(false)} />
          </FormField>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setModalOpen(false)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700">
              Cancel
            </button>
            <button type="submit" disabled={saving} className="rounded-lg bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-60">
              {saving ? 'Submitting…' : 'Submit Report'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}

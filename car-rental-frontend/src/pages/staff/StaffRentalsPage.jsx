import { useEffect, useState } from 'react';
import { CheckCircle2, KeyRound } from 'lucide-react';
import { reservationService } from '../../services/reservationService';
import { rentalService } from '../../services/rentalService';
import { extractErrorMessage } from '../../services/api';
import { formatCurrency, formatDate, formatDateTime } from '../../utils/formatters';
import LoadingSpinner from '../../components/LoadingSpinner';
import AlertBanner from '../../components/AlertBanner';
import StatusBadge from '../../components/StatusBadge';
import EmptyState from '../../components/EmptyState';
import Modal from '../../components/Modal';
import FormField, { inputClass } from '../../components/FormField';

export default function StaffRentalsPage() {
  const [approvedBookings, setApprovedBookings] = useState([]);
  const [rentals, setRentals] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const [pickupTarget, setPickupTarget] = useState(null);
  const [pickupMileage, setPickupMileage] = useState('');
  const [pickupNotes, setPickupNotes] = useState('');

  const [returnTarget, setReturnTarget] = useState(null);
  const [returnMileage, setReturnMileage] = useState('');
  const [returnNotes, setReturnNotes] = useState('');
  const [damageFee, setDamageFee] = useState('0');
  const [markMaintenance, setMarkMaintenance] = useState(false);

  const [submitting, setSubmitting] = useState(false);

  const load = async () => {
    setLoading(true);
    try {
      const [approved, allRentals] = await Promise.all([
        reservationService.listAllReservations({ status: 'APPROVED' }),
        rentalService.listAllRentals(),
      ]);
      setApprovedBookings(approved);
      setRentals(allRentals);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load rental operations'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const openPickup = (res) => {
    setPickupTarget(res);
    setPickupMileage('');
    setPickupNotes('Exterior clean, full fuel tank, spare tire checked');
    setError('');
  };

  const handlePickupSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    setSuccess('');
    try {
      const created = await rentalService.recordPickup({
        reservationId: pickupTarget.id,
        pickupMileage: Number(pickupMileage),
        pickupConditionNotes: pickupNotes.trim(),
      });
      setSuccess(`Pickup recorded for Reservation #${pickupTarget.id} (Rental #${created.id} is now ACTIVE).`);
      setPickupTarget(null);
      await load();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to record pickup'));
    } finally {
      setSubmitting(false);
    }
  };

  const openReturn = (rr) => {
    setReturnTarget(rr);
    setReturnMileage(String(rr.pickupMileage));
    setReturnNotes('Returned clean, no visible damage');
    setDamageFee('0');
    setMarkMaintenance(false);
    setError('');
  };

  const handleReturnSubmit = async (e) => {
    e.preventDefault();
    if (Number(returnMileage) < returnTarget.pickupMileage) {
      setError(`Return mileage cannot be lower than pickup mileage (${returnTarget.pickupMileage} km).`);
      return;
    }
    setSubmitting(true);
    setError('');
    setSuccess('');
    try {
      const updated = await rentalService.recordReturn(returnTarget.id, {
        returnMileage: Number(returnMileage),
        returnConditionNotes: returnNotes.trim(),
        damageFee: Number(damageFee || 0),
        markMaintenance,
      });
      setSuccess(
        `Return completed for Rental #${updated.id}. Late fee: ${formatCurrency(updated.lateFee)}, Damage fee: ${formatCurrency(updated.damageFee)}, Final total: ${formatCurrency(updated.finalTotalCost)}.`
      );
      setReturnTarget(null);
      await load();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to record return'));
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) return <LoadingSpinner label="Loading pickup & return operations…" />;

  const activeRentals = rentals.filter((r) => r.status === 'ACTIVE' || r.status === 'OVERDUE');
  const completedRentals = rentals.filter((r) => r.status === 'COMPLETED');

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Pickup &amp; Return Operations</h1>
        <p className="text-sm text-slate-500">
          Hand over approved vehicles, inspect returns, and auto-calculate late/damage charges
        </p>
      </div>

      <AlertBanner variant="error" message={error} onDismiss={() => setError('')} />
      <AlertBanner variant="success" message={success} onDismiss={() => setSuccess('')} />

      {/* Approved reservations ready for pickup */}
      <section className="space-y-3">
        <h2 className="text-base font-semibold text-slate-900 flex items-center gap-2">
          <KeyRound className="w-4 h-4 text-brand-600" />
          Ready for Pickup ({approvedBookings.length})
        </h2>
        {approvedBookings.length === 0 ? (
          <EmptyState title="No approved bookings waiting for pickup" />
        ) : (
          <div className="rounded-2xl bg-white border border-slate-200 shadow-sm overflow-x-auto">
            <table className="w-full text-sm text-left">
              <thead className="bg-slate-50 text-xs uppercase text-slate-500 border-b border-slate-200">
                <tr>
                  <th className="px-4 py-3">Res #</th>
                  <th className="px-4 py-3">Customer</th>
                  <th className="px-4 py-3">Vehicle</th>
                  <th className="px-4 py-3">Dates</th>
                  <th className="px-4 py-3 text-right">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {approvedBookings.map((r) => (
                  <tr key={r.id} className="hover:bg-slate-50/70">
                    <td className="px-4 py-3 font-mono text-xs text-slate-500">#{r.id}</td>
                    <td className="px-4 py-3">
                      <p className="font-semibold text-slate-900">{r.customerName}</p>
                      <p className="text-xs text-slate-500">{r.customerEmail}</p>
                    </td>
                    <td className="px-4 py-3">
                      <p className="text-slate-900">{r.vehicleName}</p>
                      <p className="text-xs font-mono text-slate-500">{r.licensePlate}</p>
                    </td>
                    <td className="px-4 py-3 text-xs text-slate-700">
                      {formatDate(r.pickupDate)} → {formatDate(r.returnDate)}
                    </td>
                    <td className="px-4 py-3 text-right">
                      <button
                        onClick={() => openPickup(r)}
                        className="rounded-lg bg-brand-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-brand-700 transition"
                      >
                        Record Pickup
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {/* Active rentals awaiting return */}
      <section className="space-y-3">
        <h2 className="text-base font-semibold text-slate-900 flex items-center gap-2">
          <CheckCircle2 className="w-4 h-4 text-emerald-600" />
          Active Rentals ({activeRentals.length})
        </h2>
        {activeRentals.length === 0 ? (
          <EmptyState title="No active rentals currently on the road" />
        ) : (
          <div className="rounded-2xl bg-white border border-slate-200 shadow-sm overflow-x-auto">
            <table className="w-full text-sm text-left">
              <thead className="bg-slate-50 text-xs uppercase text-slate-500 border-b border-slate-200">
                <tr>
                  <th className="px-4 py-3">Rental #</th>
                  <th className="px-4 py-3">Customer</th>
                  <th className="px-4 py-3">Vehicle</th>
                  <th className="px-4 py-3">Due Return</th>
                  <th className="px-4 py-3">Pickup Odo</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3 text-right">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {activeRentals.map((rr) => (
                  <tr key={rr.id} className="hover:bg-slate-50/70">
                    <td className="px-4 py-3 font-mono text-xs text-slate-500">#{rr.id}</td>
                    <td className="px-4 py-3 font-medium text-slate-900">{rr.customerName}</td>
                    <td className="px-4 py-3">
                      <p className="text-slate-900">{rr.vehicleName}</p>
                      <p className="text-xs font-mono text-slate-500">{rr.licensePlate}</p>
                    </td>
                    <td className="px-4 py-3 text-xs text-slate-700">{formatDate(rr.scheduledReturnDate)}</td>
                    <td className="px-4 py-3 text-xs text-slate-700">{rr.pickupMileage.toLocaleString()} km</td>
                    <td className="px-4 py-3"><StatusBadge status={rr.status} /></td>
                    <td className="px-4 py-3 text-right">
                      <button
                        onClick={() => openReturn(rr)}
                        className="rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700 transition"
                      >
                        Record Return
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {/* Completed history */}
      {completedRentals.length > 0 && (
        <section className="space-y-3">
          <h2 className="text-base font-semibold text-slate-900">Completed Rentals ({completedRentals.length})</h2>
          <div className="rounded-2xl bg-white border border-slate-200 shadow-sm overflow-x-auto">
            <table className="w-full text-sm text-left">
              <thead className="bg-slate-50 text-xs uppercase text-slate-500 border-b border-slate-200">
                <tr>
                  <th className="px-4 py-3">Rental #</th>
                  <th className="px-4 py-3">Vehicle</th>
                  <th className="px-4 py-3">Returned At</th>
                  <th className="px-4 py-3">Odometer</th>
                  <th className="px-4 py-3">Final Total</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {completedRentals.slice(0, 10).map((rr) => (
                  <tr key={rr.id}>
                    <td className="px-4 py-3 font-mono text-xs text-slate-500">#{rr.id}</td>
                    <td className="px-4 py-3 text-slate-900">{rr.vehicleName}</td>
                    <td className="px-4 py-3 text-xs text-slate-600">{formatDateTime(rr.actualReturnTime)}</td>
                    <td className="px-4 py-3 text-xs text-slate-600">
                      {rr.pickupMileage.toLocaleString()} → {rr.returnMileage?.toLocaleString()} km
                    </td>
                    <td className="px-4 py-3 font-semibold text-slate-900">{formatCurrency(rr.finalTotalCost)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      )}

      {/* Pickup modal */}
      <Modal
        open={Boolean(pickupTarget)}
        title={pickupTarget ? `Record Pickup — Reservation #${pickupTarget.id}` : 'Record Pickup'}
        onClose={() => setPickupTarget(null)}
      >
        <form onSubmit={handlePickupSubmit} className="space-y-4">
          <FormField label="Pickup Odometer (km)" required>
            <input
              type="number"
              required
              min={0}
              value={pickupMileage}
              onChange={(e) => setPickupMileage(e.target.value)}
              placeholder="e.g. 8200"
              className={inputClass(false)}
            />
          </FormField>
          <FormField label="Vehicle Condition Notes" required>
            <textarea
              rows={3}
              required
              maxLength={500}
              value={pickupNotes}
              onChange={(e) => setPickupNotes(e.target.value)}
              className={inputClass(false)}
            />
          </FormField>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setPickupTarget(null)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700">
              Cancel
            </button>
            <button type="submit" disabled={submitting} className="rounded-lg bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-60">
              {submitting ? 'Saving…' : 'Confirm Pickup'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Return modal */}
      <Modal
        open={Boolean(returnTarget)}
        title={returnTarget ? `Record Return — Rental #${returnTarget.id}` : 'Record Return'}
        onClose={() => setReturnTarget(null)}
      >
        {returnTarget && (
          <form onSubmit={handleReturnSubmit} className="space-y-4">
            <p className="text-xs text-slate-500">
              Scheduled return: <strong>{formatDate(returnTarget.scheduledReturnDate)}</strong> • Pickup odometer:{' '}
              <strong>{returnTarget.pickupMileage.toLocaleString()} km</strong>
            </p>
            <FormField label="Return Odometer (km)" required>
              <input
                type="number"
                required
                min={returnTarget.pickupMileage}
                value={returnMileage}
                onChange={(e) => setReturnMileage(e.target.value)}
                className={inputClass(false)}
              />
            </FormField>
            <FormField label="Post-Rental Condition Notes" required>
              <textarea
                rows={3}
                required
                maxLength={500}
                value={returnNotes}
                onChange={(e) => setReturnNotes(e.target.value)}
                className={inputClass(false)}
              />
            </FormField>
            <FormField label="Damage Fee ($) — optional">
              <input
                type="number"
                min="0"
                step="0.01"
                value={damageFee}
                onChange={(e) => setDamageFee(e.target.value)}
                className={inputClass(false)}
              />
            </FormField>
            <label className="flex items-center gap-2 text-sm text-slate-700">
              <input
                type="checkbox"
                checked={markMaintenance}
                onChange={(e) => setMarkMaintenance(e.target.checked)}
              />
              Flag vehicle as MAINTENANCE after return
            </label>
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setReturnTarget(null)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700">
                Cancel
              </button>
              <button type="submit" disabled={submitting} className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-60">
                {submitting ? 'Completing…' : 'Complete Return'}
              </button>
            </div>
          </form>
        )}
      </Modal>
    </div>
  );
}

import { useEffect, useState } from 'react';
import { reservationService } from '../../services/reservationService';
import { extractErrorMessage } from '../../services/api';
import { formatCurrency, formatDate } from '../../utils/formatters';
import LoadingSpinner from '../../components/LoadingSpinner';
import AlertBanner from '../../components/AlertBanner';
import StatusBadge from '../../components/StatusBadge';
import EmptyState from '../../components/EmptyState';
import Modal from '../../components/Modal';
import FormField, { inputClass } from '../../components/FormField';

const STATUS_FILTERS = ['ALL', 'PENDING', 'APPROVED', 'ACTIVE', 'COMPLETED', 'REJECTED', 'CANCELLED'];

export default function AdminReservationsPage({ defaultStatus = 'ALL', title = 'Reservation Management' }) {
  const [statusFilter, setStatusFilter] = useState(defaultStatus);
  const [reservations, setReservations] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const [rejectTarget, setRejectTarget] = useState(null);
  const [reason, setReason] = useState('');
  const [acting, setActing] = useState(false);

  const load = async (filter = statusFilter) => {
    setLoading(true);
    try {
      const params = filter === 'ALL' ? {} : { status: filter };
      setReservations(await reservationService.listAllReservations(params));
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load reservations'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load(statusFilter);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [statusFilter]);

  const handleApprove = async (id) => {
    setActing(true);
    setError('');
    setSuccess('');
    try {
      await reservationService.approveReservation(id);
      setSuccess(`Reservation #${id} approved.`);
      await load();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to approve reservation'));
    } finally {
      setActing(false);
    }
  };

  const handleRejectSubmit = async (e) => {
    e.preventDefault();
    if (!reason.trim()) {
      setError('Rejection reason is required.');
      return;
    }
    setActing(true);
    setError('');
    setSuccess('');
    try {
      await reservationService.rejectReservation(rejectTarget.id, reason.trim());
      setSuccess(`Reservation #${rejectTarget.id} rejected.`);
      setRejectTarget(null);
      setReason('');
      await load();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to reject reservation'));
    } finally {
      setActing(false);
    }
  };

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">{title}</h1>
          <p className="text-sm text-slate-500">Review, filter, approve, or reject customer bookings</p>
        </div>
        <div className="flex flex-wrap gap-1.5">
          {STATUS_FILTERS.map((st) => (
            <button
              key={st}
              onClick={() => setStatusFilter(st)}
              className={`rounded-full px-3 py-1 text-xs font-semibold transition ${
                statusFilter === st
                  ? 'bg-brand-600 text-white'
                  : 'bg-white border border-slate-200 text-slate-600 hover:bg-slate-50'
              }`}
            >
              {st}
            </button>
          ))}
        </div>
      </div>

      <AlertBanner variant="error" message={error} onDismiss={() => setError('')} />
      <AlertBanner variant="success" message={success} onDismiss={() => setSuccess('')} />

      {loading ? (
        <LoadingSpinner label="Loading reservations…" />
      ) : reservations.length === 0 ? (
        <EmptyState title={`No ${statusFilter === 'ALL' ? '' : statusFilter.toLowerCase() + ' '}reservations found`} />
      ) : (
        <div className="rounded-2xl bg-white border border-slate-200 shadow-sm overflow-x-auto">
          <table className="w-full text-sm text-left">
            <thead className="bg-slate-50 text-xs uppercase text-slate-500 border-b border-slate-200">
              <tr>
                <th className="px-4 py-3">#</th>
                <th className="px-4 py-3">Customer</th>
                <th className="px-4 py-3">Vehicle</th>
                <th className="px-4 py-3">Dates</th>
                <th className="px-4 py-3">Estimate</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {reservations.map((r) => (
                <tr key={r.id} className="hover:bg-slate-50/70">
                  <td className="px-4 py-3.5 font-mono text-xs text-slate-500">#{r.id}</td>
                  <td className="px-4 py-3.5">
                    <p className="font-semibold text-slate-900">{r.customerName}</p>
                    <p className="text-xs text-slate-500">{r.customerEmail}</p>
                  </td>
                  <td className="px-4 py-3.5">
                    <p className="text-slate-900">{r.vehicleName}</p>
                    <p className="text-xs font-mono text-slate-500">{r.licensePlate}</p>
                  </td>
                  <td className="px-4 py-3.5 text-xs text-slate-700">
                    <p>{formatDate(r.pickupDate)} → {formatDate(r.returnDate)}</p>
                    <p className="text-slate-500">{r.rentalDays} days</p>
                  </td>
                  <td className="px-4 py-3.5 font-semibold text-slate-900">{formatCurrency(r.totalEstimatedCost)}</td>
                  <td className="px-4 py-3.5">
                    <StatusBadge status={r.status} />
                    {r.rejectionReason && <p className="text-xs text-rose-600 mt-1">{r.rejectionReason}</p>}
                  </td>
                  <td className="px-4 py-3.5 text-right whitespace-nowrap space-x-1.5">
                    {r.status === 'PENDING' ? (
                      <>
                        <button
                          onClick={() => handleApprove(r.id)}
                          disabled={acting}
                          className="rounded-lg bg-emerald-600 px-2.5 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700 disabled:opacity-50"
                        >
                          Approve
                        </button>
                        <button
                          onClick={() => {
                            setRejectTarget(r);
                            setReason('');
                          }}
                          disabled={acting}
                          className="rounded-lg border border-rose-200 px-2.5 py-1.5 text-xs font-semibold text-rose-700 hover:bg-rose-50 disabled:opacity-50"
                        >
                          Reject
                        </button>
                      </>
                    ) : (
                      <span className="text-xs text-slate-400">—</span>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <Modal
        open={Boolean(rejectTarget)}
        title={rejectTarget ? `Reject Reservation #${rejectTarget.id}` : 'Reject Reservation'}
        onClose={() => setRejectTarget(null)}
      >
        <form onSubmit={handleRejectSubmit} className="space-y-4">
          <FormField label="Rejection Reason" required>
            <textarea
              rows={3}
              maxLength={255}
              value={reason}
              onChange={(e) => setReason(e.target.value)}
              placeholder="Explain why this booking request cannot be approved"
              className={inputClass(false)}
            />
          </FormField>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setRejectTarget(null)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700">
              Cancel
            </button>
            <button type="submit" disabled={acting} className="rounded-lg bg-rose-600 px-4 py-2 text-sm font-semibold text-white hover:bg-rose-700 disabled:opacity-60">
              Confirm Reject
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}

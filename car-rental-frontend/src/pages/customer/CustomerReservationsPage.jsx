import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { reservationService } from '../../services/reservationService';
import { extractErrorMessage } from '../../services/api';
import { formatCurrency, formatDate } from '../../utils/formatters';
import LoadingSpinner from '../../components/LoadingSpinner';
import EmptyState from '../../components/EmptyState';
import StatusBadge from '../../components/StatusBadge';
import AlertBanner from '../../components/AlertBanner';

export default function CustomerReservationsPage() {
  const [reservations, setReservations] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [cancellingId, setCancellingId] = useState(null);

  const load = async () => {
    setLoading(true);
    try {
      setReservations(await reservationService.listMyReservations());
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load reservations'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const handleCancel = async (id) => {
    if (!window.confirm('Cancel this reservation? The vehicle will become available to other customers.')) return;
    setCancellingId(id);
    setError('');
    setSuccess('');
    try {
      await reservationService.cancelReservation(id);
      setSuccess(`Reservation #${id} cancelled.`);
      await load();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to cancel reservation'));
    } finally {
      setCancellingId(null);
    }
  };

  if (loading) return <LoadingSpinner label="Loading your reservations…" />;

  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">My Reservations</h1>
        <p className="text-sm text-slate-500">Review booking status or cancel eligible upcoming reservations</p>
      </div>

      <AlertBanner variant="error" message={error} onDismiss={() => setError('')} />
      <AlertBanner variant="success" message={success} onDismiss={() => setSuccess('')} />

      {reservations.length === 0 ? (
        <EmptyState
          title="No reservations found"
          description="You haven't requested any vehicles yet."
          action={
            <Link to="/vehicles" className="inline-block rounded-lg bg-brand-600 px-4 py-2 text-sm font-medium text-white">
              Browse Fleet
            </Link>
          }
        />
      ) : (
        <div className="rounded-2xl bg-white border border-slate-200 shadow-sm overflow-x-auto">
          <table className="w-full text-sm text-left">
            <thead className="bg-slate-50 text-xs uppercase text-slate-500 border-b border-slate-200">
              <tr>
                <th className="px-5 py-3">#</th>
                <th className="px-5 py-3">Vehicle</th>
                <th className="px-5 py-3">Dates</th>
                <th className="px-5 py-3">Estimate</th>
                <th className="px-5 py-3">Status</th>
                <th className="px-5 py-3 text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {reservations.map((r) => {
                const canCancel = r.status === 'PENDING' || r.status === 'APPROVED';
                return (
                  <tr key={r.id} className="hover:bg-slate-50/70">
                    <td className="px-5 py-4 font-mono text-xs text-slate-500">#{r.id}</td>
                    <td className="px-5 py-4">
                      <p className="font-semibold text-slate-900">{r.vehicleName}</p>
                      <p className="text-xs text-slate-500 font-mono">{r.licensePlate}</p>
                      {r.rejectionReason && (
                        <p className="mt-1 text-xs text-rose-600">Reason: {r.rejectionReason}</p>
                      )}
                    </td>
                    <td className="px-5 py-4 text-slate-700">
                      <p>{formatDate(r.pickupDate)} → {formatDate(r.returnDate)}</p>
                      <p className="text-xs text-slate-500">{r.rentalDays} {r.rentalDays === 1 ? 'day' : 'days'}</p>
                    </td>
                    <td className="px-5 py-4 font-semibold text-slate-900">{formatCurrency(r.totalEstimatedCost)}</td>
                    <td className="px-5 py-4"><StatusBadge status={r.status} /></td>
                    <td className="px-5 py-4 text-right">
                      {canCancel ? (
                        <button
                          onClick={() => handleCancel(r.id)}
                          disabled={cancellingId === r.id}
                          className="rounded-lg border border-rose-200 px-3 py-1.5 text-xs font-semibold text-rose-700 hover:bg-rose-50 disabled:opacity-50 transition"
                        >
                          {cancellingId === r.id ? 'Cancelling…' : 'Cancel'}
                        </button>
                      ) : (
                        <span className="text-xs text-slate-400">—</span>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

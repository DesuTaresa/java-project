import { useEffect, useState } from 'react';
import { rentalService } from '../../services/rentalService';
import { extractErrorMessage } from '../../services/api';
import { formatCurrency, formatDateTime } from '../../utils/formatters';
import LoadingSpinner from '../../components/LoadingSpinner';
import EmptyState from '../../components/EmptyState';
import StatusBadge from '../../components/StatusBadge';
import AlertBanner from '../../components/AlertBanner';

export default function CustomerRentalsPage() {
  const [rentals, setRentals] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    rentalService
      .listMyRentals()
      .then(setRentals)
      .catch((err) => setError(extractErrorMessage(err, 'Failed to load rental history')))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <LoadingSpinner label="Loading rental history…" />;

  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Rental History</h1>
        <p className="text-sm text-slate-500">Actual pickups, returns, mileage, and final charges</p>
      </div>

      <AlertBanner variant="error" message={error} />

      {rentals.length === 0 ? (
        <EmptyState
          title="No rental records yet"
          description="Once you pick up an approved reservation, it will appear here."
        />
      ) : (
        <div className="space-y-4">
          {rentals.map((rr) => (
            <div key={rr.id} className="rounded-2xl bg-white border border-slate-200 p-5 shadow-sm">
              <div className="flex flex-wrap items-start justify-between gap-3 mb-4">
                <div>
                  <p className="font-bold text-slate-900">
                    {rr.vehicleName}{' '}
                    <span className="font-mono text-xs font-normal text-slate-500">({rr.licensePlate})</span>
                  </p>
                  <p className="text-xs text-slate-500">Rental #{rr.id} • Reservation #{rr.reservationId}</p>
                </div>
                <StatusBadge status={rr.status} />
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 text-xs text-slate-600">
                <div>
                  <p className="font-semibold text-slate-700 mb-0.5">Actual Pickup</p>
                  <p>{formatDateTime(rr.actualPickupTime)}</p>
                  <p className="text-slate-500">Odometer: {rr.pickupMileage.toLocaleString()} km</p>
                </div>
                <div>
                  <p className="font-semibold text-slate-700 mb-0.5">Actual Return</p>
                  <p>{formatDateTime(rr.actualReturnTime)}</p>
                  {rr.returnMileage != null && (
                    <p className="text-slate-500">Odometer: {rr.returnMileage.toLocaleString()} km</p>
                  )}
                </div>
                <div>
                  <p className="font-semibold text-slate-700 mb-0.5">Fees</p>
                  <p>Base: {formatCurrency(rr.baseEstimatedCost)}</p>
                  <p>Late: {formatCurrency(rr.lateFee)} • Damage: {formatCurrency(rr.damageFee)}</p>
                </div>
                <div>
                  <p className="font-semibold text-slate-700 mb-0.5">Final Total</p>
                  <p className="text-base font-bold text-brand-700">
                    {rr.finalTotalCost != null ? formatCurrency(rr.finalTotalCost) : 'Pending return'}
                  </p>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

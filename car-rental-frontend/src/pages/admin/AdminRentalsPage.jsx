import { useEffect, useState } from 'react';
import { rentalService } from '../../services/rentalService';
import { extractErrorMessage } from '../../services/api';
import { formatCurrency, formatDateTime } from '../../utils/formatters';
import LoadingSpinner from '../../components/LoadingSpinner';
import AlertBanner from '../../components/AlertBanner';
import StatusBadge from '../../components/StatusBadge';
import EmptyState from '../../components/EmptyState';

export default function AdminRentalsPage() {
  const [rentals, setRentals] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    rentalService
      .listAllRentals()
      .then(setRentals)
      .catch((err) => setError(extractErrorMessage(err, 'Failed to load rental records')))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <LoadingSpinner label="Loading rental records…" />;

  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Rental Records</h1>
        <p className="text-sm text-slate-500">Audit physical handovers, odometer logs, late/damage fees, and final totals</p>
      </div>

      <AlertBanner variant="error" message={error} />

      {rentals.length === 0 ? (
        <EmptyState title="No rental records yet" />
      ) : (
        <div className="rounded-2xl bg-white border border-slate-200 shadow-sm overflow-x-auto">
          <table className="w-full text-sm text-left">
            <thead className="bg-slate-50 text-xs uppercase text-slate-500 border-b border-slate-200">
              <tr>
                <th className="px-4 py-3">Rental / Res</th>
                <th className="px-4 py-3">Customer</th>
                <th className="px-4 py-3">Vehicle</th>
                <th className="px-4 py-3">Pickup / Return</th>
                <th className="px-4 py-3">Mileage</th>
                <th className="px-4 py-3">Total</th>
                <th className="px-4 py-3">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {rentals.map((rr) => (
                <tr key={rr.id} className="hover:bg-slate-50/70">
                  <td className="px-4 py-3.5 font-mono text-xs text-slate-600">
                    #{rr.id} <span className="text-slate-400">/ Res #{rr.reservationId}</span>
                  </td>
                  <td className="px-4 py-3.5 text-slate-900">{rr.customerName}</td>
                  <td className="px-4 py-3.5">
                    <p className="text-slate-900">{rr.vehicleName}</p>
                    <p className="text-xs font-mono text-slate-500">{rr.licensePlate}</p>
                  </td>
                  <td className="px-4 py-3.5 text-xs text-slate-600">
                    <p>In: {formatDateTime(rr.actualPickupTime)}</p>
                    <p>Out: {formatDateTime(rr.actualReturnTime)}</p>
                  </td>
                  <td className="px-4 py-3.5 text-xs text-slate-600">
                    <p>{rr.pickupMileage.toLocaleString()} → {rr.returnMileage != null ? `${rr.returnMileage.toLocaleString()} km` : '—'}</p>
                  </td>
                  <td className="px-4 py-3.5 text-xs">
                    <p className="font-semibold text-slate-900">
                      {rr.finalTotalCost != null ? formatCurrency(rr.finalTotalCost) : formatCurrency(rr.baseEstimatedCost)}
                    </p>
                    {(Number(rr.lateFee) > 0 || Number(rr.damageFee) > 0) && (
                      <p className="text-amber-700">
                        +{formatCurrency(rr.lateFee)} late / +{formatCurrency(rr.damageFee)} dmg
                      </p>
                    )}
                  </td>
                  <td className="px-4 py-3.5"><StatusBadge status={rr.status} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

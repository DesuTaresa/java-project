import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { CalendarCheck, CarFront, CheckCircle2, Clock } from 'lucide-react';
import { reservationService } from '../../services/reservationService';
import { rentalService } from '../../services/rentalService';
import { useAuth } from '../../hooks/useAuth';
import { formatCurrency, formatDate } from '../../utils/formatters';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusBadge from '../../components/StatusBadge';
import EmptyState from '../../components/EmptyState';

export default function CustomerOverviewPage() {
  const { user } = useAuth();
  const [reservations, setReservations] = useState([]);
  const [rentals, setRentals] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([reservationService.listMyReservations(), rentalService.listMyRentals()])
      .then(([res, rnt]) => {
        setReservations(res);
        setRentals(rnt);
      })
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <LoadingSpinner label="Loading your dashboard…" />;

  const pendingOrApproved = reservations.filter((r) => ['PENDING', 'APPROVED'].includes(r.status)).length;
  const activeCount = rentals.filter((r) => r.status === 'ACTIVE').length;
  const completedCount = rentals.filter((r) => r.status === 'COMPLETED').length;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Welcome, {user?.fullName}</h1>
          <p className="text-sm text-slate-500">Track your reservations, active trips, and rental history</p>
        </div>
        <Link
          to="/vehicles"
          className="inline-flex items-center gap-2 rounded-lg bg-brand-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-brand-700 transition"
        >
          <CarFront className="w-4 h-4" />
          Browse Fleet
        </Link>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        {[
          { label: 'Upcoming Bookings', value: pendingOrApproved, icon: Clock, color: 'text-amber-600 bg-amber-50' },
          { label: 'Active Rentals', value: activeCount, icon: CalendarCheck, color: 'text-indigo-600 bg-indigo-50' },
          { label: 'Completed Trips', value: completedCount, icon: CheckCircle2, color: 'text-emerald-600 bg-emerald-50' },
        ].map(({ label, value, icon: Icon, color }) => (
          <div key={label} className="rounded-2xl bg-white border border-slate-200 p-5 shadow-sm flex items-center gap-4">
            <div className={`p-3 rounded-xl ${color}`}>
              <Icon className="w-5 h-5" />
            </div>
            <div>
              <p className="text-2xl font-bold text-slate-900">{value}</p>
              <p className="text-xs text-slate-500">{label}</p>
            </div>
          </div>
        ))}
      </div>

      <div className="rounded-2xl bg-white border border-slate-200 shadow-sm overflow-hidden">
        <div className="px-6 py-4 border-b border-slate-100 flex items-center justify-between">
          <h2 className="font-semibold text-slate-900">Recent Reservations</h2>
          <Link to="/customer/reservations" className="text-xs font-semibold text-brand-600 hover:underline">
            View all
          </Link>
        </div>

        {reservations.length === 0 ? (
          <div className="p-6">
            <EmptyState
              title="No reservations yet"
              description="Browse available cars and pick your dates to make your first booking."
              action={
                <Link to="/vehicles" className="inline-block rounded-lg bg-brand-600 px-4 py-2 text-sm font-medium text-white">
                  Browse Vehicles
                </Link>
              }
            />
          </div>
        ) : (
          <div className="divide-y divide-slate-100">
            {reservations.slice(0, 5).map((r) => (
              <div key={r.id} className="px-6 py-4 flex flex-wrap items-center justify-between gap-3">
                <div>
                  <p className="font-semibold text-slate-900 text-sm">{r.vehicleName}</p>
                  <p className="text-xs text-slate-500">
                    {formatDate(r.pickupDate)} → {formatDate(r.returnDate)} ({r.rentalDays} days)
                  </p>
                </div>
                <div className="flex items-center gap-3">
                  <span className="text-sm font-semibold text-slate-900">{formatCurrency(r.totalEstimatedCost)}</span>
                  <StatusBadge status={r.status} />
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}

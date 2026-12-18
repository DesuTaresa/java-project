import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  CalendarClock,
  CarFront,
  CheckCircle2,
  DollarSign,
  KeyRound,
  Users,
  Wrench,
} from 'lucide-react';
import { adminService } from '../../services/adminService';
import { extractErrorMessage } from '../../services/api';
import { formatCurrency, formatDate } from '../../utils/formatters';
import LoadingSpinner from '../../components/LoadingSpinner';
import AlertBanner from '../../components/AlertBanner';
import StatusBadge from '../../components/StatusBadge';

export default function AdminDashboardPage() {
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    adminService
      .getDashboardStats()
      .then(setStats)
      .catch((err) => setError(extractErrorMessage(err, 'Failed to load dashboard statistics')))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <LoadingSpinner label="Loading dashboard metrics…" />;
  if (error) return <AlertBanner variant="error" message={error} />;
  if (!stats) return null;

  const cards = [
    { label: 'Completed Revenue', value: formatCurrency(stats.totalCompletedRevenue), icon: DollarSign, tone: 'bg-emerald-50 text-emerald-700' },
    { label: 'Total Customers', value: stats.totalCustomers, icon: Users, tone: 'bg-blue-50 text-blue-700' },
    { label: 'Available Vehicles', value: `${stats.availableVehicles} / ${stats.totalVehicles}`, icon: CarFront, tone: 'bg-indigo-50 text-indigo-700' },
    { label: 'In Maintenance', value: stats.maintenanceVehicles, icon: Wrench, tone: 'bg-orange-50 text-orange-700' },
    { label: 'Pending Bookings', value: stats.pendingReservations, icon: CalendarClock, tone: 'bg-amber-50 text-amber-700' },
    { label: 'Active Rentals', value: stats.activeRentals, icon: KeyRound, tone: 'bg-sky-50 text-sky-700' },
    { label: 'Completed Rentals', value: stats.completedRentals, icon: CheckCircle2, tone: 'bg-teal-50 text-teal-700' },
    { label: 'Approved Upcoming', value: stats.approvedReservations, icon: CalendarClock, tone: 'bg-slate-100 text-slate-700' },
  ];

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Admin Dashboard</h1>
        <p className="text-sm text-slate-500">Live fleet utilization, reservations, rentals, and completed revenue</p>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {cards.map(({ label, value, icon: Icon, tone }) => (
          <div key={label} className="rounded-2xl bg-white border border-slate-200 p-5 shadow-sm flex items-center gap-4">
            <div className={`p-3 rounded-xl ${tone}`}>
              <Icon className="w-5 h-5" />
            </div>
            <div>
              <p className="text-xl font-bold text-slate-900">{value}</p>
              <p className="text-xs text-slate-500">{label}</p>
            </div>
          </div>
        ))}
      </div>

      <div className="rounded-2xl bg-white border border-slate-200 shadow-sm overflow-hidden">
        <div className="px-6 py-4 border-b border-slate-100 flex items-center justify-between">
          <h2 className="font-semibold text-slate-900">Recent Reservations</h2>
          <Link to="/admin/reservations" className="text-xs font-semibold text-brand-600 hover:underline">
            View all →
          </Link>
        </div>

        {!stats.recentReservations?.length ? (
          <p className="p-6 text-sm text-slate-500">No reservations yet.</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm text-left">
              <thead className="bg-slate-50 text-xs uppercase text-slate-500 border-b border-slate-200">
                <tr>
                  <th className="px-5 py-3">Customer</th>
                  <th className="px-5 py-3">Vehicle</th>
                  <th className="px-5 py-3">Dates</th>
                  <th className="px-5 py-3">Estimate</th>
                  <th className="px-5 py-3">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {stats.recentReservations.map((r) => (
                  <tr key={r.id} className="hover:bg-slate-50/70">
                    <td className="px-5 py-3.5">
                      <p className="font-medium text-slate-900">{r.customerName}</p>
                      <p className="text-xs text-slate-500">{r.customerEmail}</p>
                    </td>
                    <td className="px-5 py-3.5 text-slate-700">{r.vehicleName}</td>
                    <td className="px-5 py-3.5 text-slate-600 text-xs">
                      {formatDate(r.pickupDate)} → {formatDate(r.returnDate)}
                    </td>
                    <td className="px-5 py-3.5 font-semibold text-slate-900">{formatCurrency(r.totalEstimatedCost)}</td>
                    <td className="px-5 py-3.5"><StatusBadge status={r.status} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}

import { useEffect, useState } from 'react';
import { adminService } from '../../services/adminService';
import { extractErrorMessage } from '../../services/api';
import { formatDate } from '../../utils/formatters';
import LoadingSpinner from '../../components/LoadingSpinner';
import AlertBanner from '../../components/AlertBanner';
import StatusBadge from '../../components/StatusBadge';
import EmptyState from '../../components/EmptyState';

export default function AdminCustomersPage() {
  const [customers, setCustomers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const load = async () => {
    setLoading(true);
    try {
      setCustomers(await adminService.listCustomers());
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load customers'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const toggleStatus = async (c) => {
    setError('');
    setSuccess('');
    try {
      await adminService.updateUserStatus(c.userId, !c.active);
      setSuccess(`${c.fullName} is now ${!c.active ? 'active' : 'deactivated'}.`);
      await load();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to update account status'));
    }
  };

  if (loading) return <LoadingSpinner label="Loading customer accounts…" />;

  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Customer Accounts</h1>
        <p className="text-sm text-slate-500">Monitor registered customers and control account access</p>
      </div>

      <AlertBanner variant="error" message={error} onDismiss={() => setError('')} />
      <AlertBanner variant="success" message={success} onDismiss={() => setSuccess('')} />

      {customers.length === 0 ? (
        <EmptyState title="No customers found" />
      ) : (
        <div className="rounded-2xl bg-white border border-slate-200 shadow-sm overflow-x-auto">
          <table className="w-full text-sm text-left">
            <thead className="bg-slate-50 text-xs uppercase text-slate-500 border-b border-slate-200">
              <tr>
                <th className="px-5 py-3">Customer</th>
                <th className="px-5 py-3">Phone</th>
                <th className="px-5 py-3">Driver License</th>
                <th className="px-5 py-3">Status</th>
                <th className="px-5 py-3 text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {customers.map((c) => (
                <tr key={c.customerId} className="hover:bg-slate-50/70">
                  <td className="px-5 py-3.5">
                    <p className="font-semibold text-slate-900">{c.fullName}</p>
                    <p className="text-xs text-slate-500">{c.email}</p>
                  </td>
                  <td className="px-5 py-3.5 text-slate-700">{c.phone}</td>
                  <td className="px-5 py-3.5 text-slate-700">
                    <p className="font-mono text-xs">{c.driverLicenseNumber}</p>
                    <p className="text-xs text-slate-500">Exp: {formatDate(c.licenseExpiryDate)}</p>
                  </td>
                  <td className="px-5 py-3.5">
                    <StatusBadge status={c.active ? 'ACTIVE' : 'INACTIVE'} />
                  </td>
                  <td className="px-5 py-3.5 text-right">
                    <button
                      onClick={() => toggleStatus(c)}
                      className={`rounded-lg border px-3 py-1.5 text-xs font-semibold transition ${
                        c.active
                          ? 'border-rose-200 text-rose-700 hover:bg-rose-50'
                          : 'border-emerald-200 text-emerald-700 hover:bg-emerald-50'
                      }`}
                    >
                      {c.active ? 'Deactivate' : 'Activate'}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Plus } from 'lucide-react';
import { adminService } from '../../services/adminService';
import { extractErrorMessage } from '../../services/api';
import { formatDate, todayIso } from '../../utils/formatters';
import LoadingSpinner from '../../components/LoadingSpinner';
import AlertBanner from '../../components/AlertBanner';
import StatusBadge from '../../components/StatusBadge';
import Modal from '../../components/Modal';
import FormField, { inputClass } from '../../components/FormField';

const staffSchema = z.object({
  fullName: z.string().trim().min(2, 'Full name is required').max(120),
  email: z.string().trim().email('Valid email required').max(150),
  password: z.string().min(8, 'Min 8 characters').max(72),
  phone: z.string().trim().min(5, 'Phone required').max(25),
  employeeCode: z.string().trim().min(3, 'Employee code required').max(30),
  branchLocation: z.string().trim().min(2, 'Branch required').max(100),
  hireDate: z.string().min(1, 'Hire date required'),
});

export default function AdminStaffPage() {
  const [staff, setStaff] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [modalOpen, setModalOpen] = useState(false);

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(staffSchema),
    defaultValues: { hireDate: todayIso() },
  });

  const load = async () => {
    setLoading(true);
    try {
      setStaff(await adminService.listStaff());
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load staff accounts'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const onCreate = async (values) => {
    setError('');
    setSuccess('');
    try {
      await adminService.createStaff(values);
      setSuccess(`Staff account created for ${values.fullName}.`);
      setModalOpen(false);
      reset({ hireDate: todayIso() });
      await load();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to create staff account'));
    }
  };

  const toggleStatus = async (s) => {
    setError('');
    setSuccess('');
    try {
      await adminService.updateUserStatus(s.userId, !s.active);
      setSuccess(`${s.fullName} is now ${!s.active ? 'active' : 'deactivated'}.`);
      await load();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to update staff status'));
    }
  };

  if (loading) return <LoadingSpinner label="Loading staff directory…" />;

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Rental Staff</h1>
          <p className="text-sm text-slate-500">Onboard branch staff who approve bookings and handle pickups/returns</p>
        </div>
        <button
          onClick={() => setModalOpen(true)}
          className="inline-flex items-center gap-2 rounded-lg bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700 transition"
        >
          <Plus className="w-4 h-4" />
          Add Staff Account
        </button>
      </div>

      <AlertBanner variant="error" message={error} onDismiss={() => setError('')} />
      <AlertBanner variant="success" message={success} onDismiss={() => setSuccess('')} />

      <div className="rounded-2xl bg-white border border-slate-200 shadow-sm overflow-x-auto">
        <table className="w-full text-sm text-left">
          <thead className="bg-slate-50 text-xs uppercase text-slate-500 border-b border-slate-200">
            <tr>
              <th className="px-5 py-3">Staff Member</th>
              <th className="px-5 py-3">Employee Code</th>
              <th className="px-5 py-3">Branch</th>
              <th className="px-5 py-3">Hire Date</th>
              <th className="px-5 py-3">Status</th>
              <th className="px-5 py-3 text-right">Action</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {staff.map((s) => (
              <tr key={s.staffId} className="hover:bg-slate-50/70">
                <td className="px-5 py-3.5">
                  <p className="font-semibold text-slate-900">{s.fullName}</p>
                  <p className="text-xs text-slate-500">{s.email}</p>
                </td>
                <td className="px-5 py-3.5 font-mono text-xs text-slate-700">{s.employeeCode}</td>
                <td className="px-5 py-3.5 text-slate-700">{s.branchLocation}</td>
                <td className="px-5 py-3.5 text-slate-600">{formatDate(s.hireDate)}</td>
                <td className="px-5 py-3.5"><StatusBadge status={s.active ? 'ACTIVE' : 'INACTIVE'} /></td>
                <td className="px-5 py-3.5 text-right">
                  <button
                    onClick={() => toggleStatus(s)}
                    className={`rounded-lg border px-3 py-1.5 text-xs font-semibold ${
                      s.active
                        ? 'border-rose-200 text-rose-700 hover:bg-rose-50'
                        : 'border-emerald-200 text-emerald-700 hover:bg-emerald-50'
                    }`}
                  >
                    {s.active ? 'Deactivate' : 'Activate'}
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <Modal open={modalOpen} title="Add Rental Staff Account" onClose={() => setModalOpen(false)} maxWidth="max-w-xl">
        <form onSubmit={handleSubmit(onCreate)} className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <FormField label="Full Name" required error={errors.fullName?.message}>
            <input type="text" className={inputClass(Boolean(errors.fullName))} {...register('fullName')} />
          </FormField>
          <FormField label="Email" required error={errors.email?.message}>
            <input type="email" className={inputClass(Boolean(errors.email))} {...register('email')} />
          </FormField>
          <FormField label="Temporary Password" required error={errors.password?.message}>
            <input type="password" className={inputClass(Boolean(errors.password))} {...register('password')} />
          </FormField>
          <FormField label="Phone" required error={errors.phone?.message}>
            <input type="tel" className={inputClass(Boolean(errors.phone))} {...register('phone')} />
          </FormField>
          <FormField label="Employee Code" required error={errors.employeeCode?.message}>
            <input type="text" placeholder="EMP-002" className={inputClass(Boolean(errors.employeeCode))} {...register('employeeCode')} />
          </FormField>
          <FormField label="Branch Location" required error={errors.branchLocation?.message}>
            <input type="text" placeholder="Airport Branch" className={inputClass(Boolean(errors.branchLocation))} {...register('branchLocation')} />
          </FormField>
          <FormField label="Hire Date" required error={errors.hireDate?.message}>
            <input type="date" className={inputClass(Boolean(errors.hireDate))} {...register('hireDate')} />
          </FormField>
          <div className="sm:col-span-2 flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setModalOpen(false)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700">
              Cancel
            </button>
            <button type="submit" disabled={isSubmitting} className="rounded-lg bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-60">
              {isSubmitting ? 'Creating…' : 'Create Staff Account'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}

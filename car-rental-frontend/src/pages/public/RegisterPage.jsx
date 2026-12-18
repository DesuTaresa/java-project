import { useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { UserPlus } from 'lucide-react';
import { registerSchema } from '../../forms/authSchemas';
import { useAuth } from '../../hooks/useAuth';
import { extractErrorMessage } from '../../services/api';
import { roleHomePath, todayIso } from '../../utils/formatters';
import AlertBanner from '../../components/AlertBanner';
import FormField, { inputClass } from '../../components/FormField';

export default function RegisterPage() {
  const { user, isAuthenticated, register: registerAccount } = useAuth();
  const navigate = useNavigate();
  const [serverError, setServerError] = useState('');

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(registerSchema),
    defaultValues: {
      fullName: '',
      email: '',
      password: '',
      confirmPassword: '',
      phone: '',
      driverLicenseNumber: '',
      licenseExpiryDate: '',
      address: '',
    },
  });

  if (isAuthenticated) {
    return <Navigate to={roleHomePath(user.role)} replace />;
  }

  const onSubmit = async (values) => {
    setServerError('');
    try {
      const { confirmPassword: _ignored, ...payload } = values;
      await registerAccount(payload);
      navigate('/login', {
        replace: true,
        state: { registeredMessage: 'Account created successfully. Please sign in.' },
      });
    } catch (err) {
      setServerError(extractErrorMessage(err, 'Registration failed'));
    }
  };

  return (
    <div className="max-w-2xl mx-auto px-4 py-10">
      <div className="rounded-2xl bg-white border border-slate-200 shadow-sm p-8">
        <div className="text-center mb-6">
          <h1 className="text-2xl font-bold text-slate-900">Create your customer account</h1>
          <p className="mt-1 text-sm text-slate-500">
            Register once to browse availability and book vehicles online
          </p>
        </div>

        {serverError && (
          <div className="mb-5">
            <AlertBanner variant="error" message={serverError} onDismiss={() => setServerError('')} />
          </div>
        )}

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <FormField label="Full Name" required error={errors.fullName?.message}>
              <input
                type="text"
                placeholder="Jane Doe"
                className={inputClass(Boolean(errors.fullName))}
                {...register('fullName')}
              />
            </FormField>

            <FormField label="Email Address" required error={errors.email?.message}>
              <input
                type="email"
                placeholder="jane@example.com"
                className={inputClass(Boolean(errors.email))}
                {...register('email')}
              />
            </FormField>

            <FormField label="Password" required error={errors.password?.message}>
              <input
                type="password"
                placeholder="Minimum 8 characters"
                className={inputClass(Boolean(errors.password))}
                {...register('password')}
              />
            </FormField>

            <FormField label="Confirm Password" required error={errors.confirmPassword?.message}>
              <input
                type="password"
                placeholder="Re-enter password"
                className={inputClass(Boolean(errors.confirmPassword))}
                {...register('confirmPassword')}
              />
            </FormField>

            <FormField label="Phone Number" required error={errors.phone?.message}>
              <input
                type="tel"
                placeholder="+1-555-0199"
                className={inputClass(Boolean(errors.phone))}
                {...register('phone')}
              />
            </FormField>

            <FormField label="Driver License Number" required error={errors.driverLicenseNumber?.message}>
              <input
                type="text"
                placeholder="DL-123456789"
                className={inputClass(Boolean(errors.driverLicenseNumber))}
                {...register('driverLicenseNumber')}
              />
            </FormField>

            <FormField label="License Expiry Date" required error={errors.licenseExpiryDate?.message}>
              <input
                type="date"
                min={todayIso()}
                className={inputClass(Boolean(errors.licenseExpiryDate))}
                {...register('licenseExpiryDate')}
              />
            </FormField>

            <FormField label="Address" required error={errors.address?.message}>
              <input
                type="text"
                placeholder="42 Oak Avenue, Apt 3B"
                className={inputClass(Boolean(errors.address))}
                {...register('address')}
              />
            </FormField>
          </div>

          <button
            type="submit"
            disabled={isSubmitting}
            className="w-full inline-flex items-center justify-center gap-2 rounded-lg bg-brand-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-60 transition mt-2"
          >
            <UserPlus className="w-4 h-4" />
            {isSubmitting ? 'Creating account…' : 'Create Account'}
          </button>
        </form>

        <p className="mt-6 text-center text-sm text-slate-600">
          Already have an account?{' '}
          <Link to="/login" className="font-semibold text-brand-600 hover:text-brand-700">
            Sign in
          </Link>
        </p>
      </div>
    </div>
  );
}

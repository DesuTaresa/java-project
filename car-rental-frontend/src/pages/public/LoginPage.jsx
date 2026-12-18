import { useState } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { LogIn } from 'lucide-react';
import { loginSchema } from '../../forms/authSchemas';
import { useAuth } from '../../hooks/useAuth';
import { extractErrorMessage } from '../../services/api';
import { roleHomePath } from '../../utils/formatters';
import AlertBanner from '../../components/AlertBanner';
import FormField, { inputClass } from '../../components/FormField';

export default function LoginPage() {
  const { user, isAuthenticated, login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [serverError, setServerError] = useState('');

  const registeredMessage = location.state?.registeredMessage;
  const fromPath = location.state?.from?.pathname;

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: '', password: '' },
  });

  if (isAuthenticated) {
    return <Navigate to={roleHomePath(user.role)} replace />;
  }

  const onSubmit = async (values) => {
    setServerError('');
    try {
      const profile = await login(values);
      const target =
        fromPath && !['/login', '/register'].includes(fromPath)
          ? fromPath
          : roleHomePath(profile.role);
      navigate(target, { replace: true });
    } catch (err) {
      setServerError(extractErrorMessage(err, 'Invalid email or password'));
    }
  };

  return (
    <div className="max-w-md mx-auto px-4 py-12">
      <div className="rounded-2xl bg-white border border-slate-200 shadow-sm p-8">
        <div className="text-center mb-6">
          <h1 className="text-2xl font-bold text-slate-900">Welcome back</h1>
          <p className="mt-1 text-sm text-slate-500">Sign in to manage bookings or fleet operations</p>
        </div>

        <div className="space-y-3 mb-5">
          {registeredMessage && <AlertBanner variant="success" message={registeredMessage} />}
          {serverError && (
            <AlertBanner variant="error" message={serverError} onDismiss={() => setServerError('')} />
          )}
        </div>

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
          <FormField label="Email Address" required error={errors.email?.message}>
            <input
              type="email"
              autoComplete="email"
              placeholder="you@example.com"
              className={inputClass(Boolean(errors.email))}
              {...register('email')}
            />
          </FormField>

          <FormField label="Password" required error={errors.password?.message}>
            <input
              type="password"
              autoComplete="current-password"
              placeholder="••••••••"
              className={inputClass(Boolean(errors.password))}
              {...register('password')}
            />
          </FormField>

          <button
            type="submit"
            disabled={isSubmitting}
            className="w-full inline-flex items-center justify-center gap-2 rounded-lg bg-brand-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-60 transition"
          >
            <LogIn className="w-4 h-4" />
            {isSubmitting ? 'Signing in…' : 'Sign In'}
          </button>
        </form>

        <p className="mt-6 text-center text-sm text-slate-600">
          New customer?{' '}
          <Link to="/register" className="font-semibold text-brand-600 hover:text-brand-700">
            Create an account
          </Link>
        </p>

        <div className="mt-6 rounded-xl bg-slate-50 border border-slate-200 p-3 text-xs text-slate-500 space-y-1">
          <p className="font-semibold text-slate-700">Local Dev Test Accounts:</p>
          <p>Admin: <span className="font-mono">admin@carrental.local</span> / <span className="font-mono">Admin123!</span></p>
          <p>Staff: <span className="font-mono">staff@carrental.local</span> / <span className="font-mono">Staff123!</span></p>
          <p>Customer: <span className="font-mono">customer@carrental.local</span> / <span className="font-mono">Customer123!</span></p>
        </div>
      </div>
    </div>
  );
}

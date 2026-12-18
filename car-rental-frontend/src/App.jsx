import { useCallback, useEffect, useState } from 'react';
import { CarFront, CheckCircle2, RefreshCw, XCircle } from 'lucide-react';
import api, { extractErrorMessage } from './services/api';

export default function App() {
  const [status, setStatus] = useState({ loading: true, data: null, error: null });

  const checkHealth = useCallback(async () => {
    setStatus({ loading: true, data: null, error: null });
    try {
      const res = await api.get('/health');
      setStatus({ loading: false, data: res.data?.data ?? null, error: null });
    } catch (err) {
      setStatus({
        loading: false,
        data: err?.response?.data?.data ?? null,
        error: extractErrorMessage(err, 'Unable to reach Tomcat backend'),
      });
    }
  }, []);

  useEffect(() => {
    checkHealth();
  }, [checkHealth]);

  const isUp = status.data?.status === 'UP' && !status.error;

  return (
    <div className="min-h-screen flex items-center justify-center p-6 bg-slate-50">
      <div className="w-full max-w-lg rounded-2xl bg-white shadow-sm border border-slate-200 p-8">
        <div className="flex items-center gap-3 mb-6">
          <div className="p-3 rounded-xl bg-brand-900 text-white">
            <CarFront className="w-6 h-6" />
          </div>
          <div>
            <h1 className="text-xl font-bold text-slate-900">Car Rental Management System</h1>
            <p className="text-sm text-slate-500">Frontend Phase 1 — Connectivity Check</p>
          </div>
        </div>

        <div className="rounded-xl bg-slate-50 border border-slate-200 p-4 mb-6">
          {status.loading ? (
            <p className="text-sm text-slate-600 flex items-center gap-2">
              <RefreshCw className="w-4 h-4 animate-spin" />
              Checking backend connection…
            </p>
          ) : isUp ? (
            <div className="space-y-1 text-sm">
              <p className="font-semibold text-emerald-700 flex items-center gap-2">
                <CheckCircle2 className="w-4 h-4" />
                Backend &amp; Database Connected
              </p>
              <p className="text-slate-600">Container: {status.data.servletContainer}</p>
              <p className="text-slate-600">Database: {status.data.database}</p>
            </div>
          ) : (
            <div className="space-y-1 text-sm">
              <p className="font-semibold text-rose-700 flex items-center gap-2">
                <XCircle className="w-4 h-4" />
                Backend Check Failed
              </p>
              <p className="text-slate-600">{status.error}</p>
              {status.data?.database && (
                <p className="text-slate-500">Database status: {status.data.database}</p>
              )}
            </div>
          )}
        </div>

        <button
          onClick={checkHealth}
          disabled={status.loading}
          className="w-full inline-flex items-center justify-center gap-2 rounded-lg bg-brand-600 px-4 py-2.5 text-sm font-medium text-white hover:bg-brand-700 disabled:opacity-60 transition"
        >
          <RefreshCw className={`w-4 h-4 ${status.loading ? 'animate-spin' : ''}`} />
          Recheck Connection
        </button>

        <p className="mt-4 text-xs text-slate-400 text-center">
          API Target: {import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/car-rental/api'}
        </p>
      </div>
    </div>
  );
}

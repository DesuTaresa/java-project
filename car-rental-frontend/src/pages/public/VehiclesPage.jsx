import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { RotateCcw, Search } from 'lucide-react';
import { vehicleService } from '../../services/vehicleService';
import { extractErrorMessage } from '../../services/api';
import { todayIso } from '../../utils/formatters';
import VehicleCard from '../../components/VehicleCard';
import LoadingSpinner from '../../components/LoadingSpinner';
import EmptyState from '../../components/EmptyState';
import AlertBanner from '../../components/AlertBanner';

const INITIAL_FILTERS = {
  q: '',
  categoryId: '',
  transmission: '',
  fuelType: '',
  minSeats: '',
  maxRate: '',
  pickupDate: '',
  returnDate: '',
};

export default function VehiclesPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const [categories, setCategories] = useState([]);
  const [vehicles, setVehicles] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [filters, setFilters] = useState(() => ({
    ...INITIAL_FILTERS,
    q: searchParams.get('q') || '',
    categoryId: searchParams.get('categoryId') || '',
    transmission: searchParams.get('transmission') || '',
    fuelType: searchParams.get('fuelType') || '',
    minSeats: searchParams.get('minSeats') || '',
    maxRate: searchParams.get('maxRate') || '',
    pickupDate: searchParams.get('pickupDate') || '',
    returnDate: searchParams.get('returnDate') || '',
  }));

  useEffect(() => {
    vehicleService.listCategories().then(setCategories).catch(() => setCategories([]));
  }, []);

  const fetchVehicles = async (activeFilters) => {
    setLoading(true);
    setError('');
    try {
      const data = await vehicleService.listVehicles(activeFilters);
      setVehicles(data);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load vehicles'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchVehicles(filters);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleApply = (e) => {
    e.preventDefault();
    if ((filters.pickupDate && !filters.returnDate) || (!filters.pickupDate && filters.returnDate)) {
      setError('Select both pickup date and return date to check availability.');
      return;
    }
    const nextParams = new URLSearchParams();
    Object.entries(filters).forEach(([k, v]) => {
      if (v) nextParams.set(k, v);
    });
    setSearchParams(nextParams);
    fetchVehicles(filters);
  };

  const handleReset = () => {
    setFilters(INITIAL_FILTERS);
    setSearchParams({});
    fetchVehicles(INITIAL_FILTERS);
  };

  const dateQuery =
    filters.pickupDate && filters.returnDate
      ? `?pickupDate=${encodeURIComponent(filters.pickupDate)}&returnDate=${encodeURIComponent(filters.returnDate)}`
      : '';

  const update = (key) => (e) => setFilters((prev) => ({ ...prev, [key]: e.target.value }));

  const fieldCls =
    'w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-brand-600 focus:outline-none focus:ring-2 focus:ring-brand-100';

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 py-8">
      <div className="mb-6">
        <h1 className="text-2xl font-bold text-slate-900">Browse Our Fleet</h1>
        <p className="text-sm text-slate-500">Filter by dates, category, specs, and daily budget</p>
      </div>

      <form
        onSubmit={handleApply}
        className="rounded-2xl bg-white border border-slate-200 shadow-sm p-5 mb-6 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4"
      >
        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Search</label>
          <input
            type="text"
            placeholder="Make, model, or plate…"
            value={filters.q}
            onChange={update('q')}
            className={fieldCls}
          />
        </div>

        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Category</label>
          <select value={filters.categoryId} onChange={update('categoryId')} className={fieldCls}>
            <option value="">All Categories</option>
            {categories.map((c) => (
              <option key={c.id} value={c.id}>{c.name}</option>
            ))}
          </select>
        </div>

        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Transmission</label>
          <select value={filters.transmission} onChange={update('transmission')} className={fieldCls}>
            <option value="">Any</option>
            <option value="AUTOMATIC">Automatic</option>
            <option value="MANUAL">Manual</option>
          </select>
        </div>

        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Fuel Type</label>
          <select value={filters.fuelType} onChange={update('fuelType')} className={fieldCls}>
            <option value="">Any</option>
            <option value="PETROL">Petrol</option>
            <option value="DIESEL">Diesel</option>
            <option value="HYBRID">Hybrid</option>
            <option value="ELECTRIC">Electric</option>
          </select>
        </div>

        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Min Seats</label>
          <input
            type="number"
            min="1"
            max="20"
            placeholder="e.g. 5"
            value={filters.minSeats}
            onChange={update('minSeats')}
            className={fieldCls}
          />
        </div>

        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Max Daily Rate ($)</label>
          <input
            type="number"
            min="1"
            step="5"
            placeholder="e.g. 100"
            value={filters.maxRate}
            onChange={update('maxRate')}
            className={fieldCls}
          />
        </div>

        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Pickup Date</label>
          <input
            type="date"
            min={todayIso()}
            value={filters.pickupDate}
            onChange={update('pickupDate')}
            className={fieldCls}
          />
        </div>

        <div>
          <label className="block text-xs font-semibold text-slate-600 mb-1">Return Date</label>
          <input
            type="date"
            min={filters.pickupDate || todayIso()}
            value={filters.returnDate}
            onChange={update('returnDate')}
            className={fieldCls}
          />
        </div>

        <div className="sm:col-span-2 lg:col-span-4 flex flex-wrap justify-end gap-2 pt-1">
          <button
            type="button"
            onClick={handleReset}
            className="inline-flex items-center gap-1.5 rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 transition"
          >
            <RotateCcw className="w-4 h-4" />
            Reset
          </button>
          <button
            type="submit"
            className="inline-flex items-center gap-1.5 rounded-lg bg-brand-600 px-5 py-2 text-sm font-semibold text-white hover:bg-brand-700 transition"
          >
            <Search className="w-4 h-4" />
            Apply Filters
          </button>
        </div>
      </form>

      {error && (
        <div className="mb-6">
          <AlertBanner variant="error" message={error} onDismiss={() => setError('')} />
        </div>
      )}

      {loading ? (
        <LoadingSpinner label="Searching vehicles…" />
      ) : vehicles.length === 0 ? (
        <EmptyState
          title="No matching vehicles found"
          description="Try clearing a filter or choosing different pickup/return dates."
        />
      ) : (
        <>
          <p className="text-xs font-medium text-slate-500 mb-4">
            Showing {vehicles.length} {vehicles.length === 1 ? 'vehicle' : 'vehicles'}
          </p>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
            {vehicles.map((v) => (
              <VehicleCard key={v.id} vehicle={v} queryString={dateQuery} />
            ))}
          </div>
        </>
      )}
    </div>
  );
}

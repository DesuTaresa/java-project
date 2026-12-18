import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowRight, CalendarCheck, Search, ShieldCheck, Sparkles } from 'lucide-react';
import { vehicleService } from '../../services/vehicleService';
import { todayIso } from '../../utils/formatters';
import VehicleCard from '../../components/VehicleCard';
import LoadingSpinner from '../../components/LoadingSpinner';

export default function HomePage() {
  const navigate = useNavigate();
  const [featured, setFeatured] = useState([]);
  const [loading, setLoading] = useState(true);
  const [pickupDate, setPickupDate] = useState('');
  const [returnDate, setReturnDate] = useState('');

  useEffect(() => {
    vehicleService
      .listVehicles()
      .then((list) => setFeatured(list.slice(0, 4)))
      .catch(() => setFeatured([]))
      .finally(() => setLoading(false));
  }, []);

  const handleQuickSearch = (e) => {
    e.preventDefault();
    const params = new URLSearchParams();
    if (pickupDate && returnDate) {
      params.set('pickupDate', pickupDate);
      params.set('returnDate', returnDate);
    }
    navigate(`/vehicles${params.toString() ? `?${params.toString()}` : ''}`);
  };

  return (
    <div>
      {/* Hero section */}
      <section className="bg-brand-900 text-white">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 py-16 lg:py-20">
          <div className="max-w-2xl">
            <span className="inline-flex items-center gap-1.5 rounded-full bg-white/10 px-3 py-1 text-xs font-medium text-blue-200 mb-4">
              <Sparkles className="w-3.5 h-3.5" />
              Real-time availability &amp; instant cost estimates
            </span>
            <h1 className="text-3xl sm:text-5xl font-extrabold tracking-tight leading-tight">
              Rent the right car for every trip.
            </h1>
            <p className="mt-4 text-base sm:text-lg text-slate-300">
              Browse verified vehicles, check live date availability with zero double-booking risk,
              and submit your reservation in seconds.
            </p>
          </div>

          <form
            onSubmit={handleQuickSearch}
            className="mt-8 bg-white rounded-2xl p-4 shadow-xl max-w-3xl grid grid-cols-1 sm:grid-cols-3 gap-3 text-slate-900"
          >
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Pickup Date</label>
              <input
                type="date"
                min={todayIso()}
                value={pickupDate}
                onChange={(e) => setPickupDate(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-brand-600 focus:outline-none focus:ring-2 focus:ring-brand-100"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Return Date</label>
              <input
                type="date"
                min={pickupDate || todayIso()}
                value={returnDate}
                onChange={(e) => setReturnDate(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-brand-600 focus:outline-none focus:ring-2 focus:ring-brand-100"
              />
            </div>
            <div className="flex items-end">
              <button
                type="submit"
                className="w-full inline-flex items-center justify-center gap-2 rounded-lg bg-brand-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-brand-700 transition"
              >
                <Search className="w-4 h-4" />
                Find Available Cars
              </button>
            </div>
          </form>
        </div>
      </section>

      {/* Feature highlights */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 py-12">
        <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
          {[
            {
              icon: CalendarCheck,
              title: 'Overlap-Protected Booking',
              desc: 'Database-locked reservations prevent double bookings across simultaneous requests.',
            },
            {
              icon: ShieldCheck,
              title: 'Locked Daily Rates',
              desc: 'Your quoted rate is snapshotted when you book—no surprise price hikes later.',
            },
            {
              icon: Search,
              title: 'Flexible Fleet Filtering',
              desc: 'Filter instantly by category, transmission, fuel type, seats, budget, and dates.',
            },
          ].map(({ icon: Icon, title, desc }) => (
            <div key={title} className="rounded-2xl bg-white border border-slate-200 p-6 shadow-sm">
              <div className="w-10 h-10 rounded-xl bg-brand-50 text-brand-600 flex items-center justify-center mb-4">
                <Icon className="w-5 h-5" />
              </div>
              <h3 className="font-semibold text-slate-900">{title}</h3>
              <p className="mt-1.5 text-sm text-slate-600">{desc}</p>
            </div>
          ))}
        </div>
      </section>

      {/* Featured vehicles */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 pb-12">
        <div className="flex items-center justify-between mb-6">
          <div>
            <h2 className="text-2xl font-bold text-slate-900">Featured Vehicles</h2>
            <p className="text-sm text-slate-500">Ready for pickup right now</p>
          </div>
          <Link
            to="/vehicles"
            className="inline-flex items-center gap-1.5 text-sm font-semibold text-brand-600 hover:text-brand-700"
          >
            View all
            <ArrowRight className="w-4 h-4" />
          </Link>
        </div>

        {loading ? (
          <LoadingSpinner label="Loading fleet…" />
        ) : featured.length === 0 ? (
          <p className="text-sm text-slate-500">No available vehicles found. Ensure Tomcat and MySQL are running.</p>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
            {featured.map((v) => (
              <VehicleCard key={v.id} vehicle={v} />
            ))}
          </div>
        )}
      </section>
    </div>
  );
}

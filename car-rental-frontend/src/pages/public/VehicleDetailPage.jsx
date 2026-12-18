import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { ArrowLeft, CalendarCheck, CheckCircle2, Fuel, Gauge, Users, XCircle } from 'lucide-react';
import { vehicleService } from '../../services/vehicleService';
import { reservationService } from '../../services/reservationService';
import { extractErrorMessage } from '../../services/api';
import { useAuth } from '../../hooks/useAuth';
import { formatCurrency, todayIso } from '../../utils/formatters';
import LoadingSpinner from '../../components/LoadingSpinner';
import AlertBanner from '../../components/AlertBanner';
import StatusBadge from '../../components/StatusBadge';

export default function VehicleDetailPage() {
  const { id } = useParams();
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const location = useLocation();
  const { user, isAuthenticated } = useAuth();

  const [vehicle, setVehicle] = useState(null);
  const [selectedImage, setSelectedImage] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [pickupDate, setPickupDate] = useState(searchParams.get('pickupDate') || '');
  const [returnDate, setReturnDate] = useState(searchParams.get('returnDate') || '');
  const [notes, setNotes] = useState('');
  const [availability, setAvailability] = useState(null);
  const [checking, setChecking] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [bookingMessage, setBookingMessage] = useState('');

  useEffect(() => {
    setLoading(true);
    vehicleService
      .getVehicle(id)
      .then((v) => {
        setVehicle(v);
        setSelectedImage(
          v.primaryImageUrl ||
            v.images?.[0]?.imageUrl ||
            `https://placehold.co/900x560?text=${encodeURIComponent(`${v.make} ${v.model}`)}`
        );
      })
      .catch((err) => setError(extractErrorMessage(err, 'Vehicle not found')))
      .finally(() => setLoading(false));
  }, [id]);

  // Automatically check availability when both valid dates are selected
  useEffect(() => {
    if (!pickupDate || !returnDate || returnDate <= pickupDate) {
      setAvailability(null);
      return;
    }
    let cancelled = false;
    setChecking(true);
    setError('');
    reservationService
      .checkAvailability({ vehicleId: id, pickupDate, returnDate })
      .then((res) => {
        if (!cancelled) setAvailability(res);
      })
      .catch((err) => {
        if (!cancelled) {
          setAvailability(null);
          setError(extractErrorMessage(err, 'Failed to check availability'));
        }
      })
      .finally(() => {
        if (!cancelled) setChecking(false);
      });
    return () => {
      cancelled = true;
    };
  }, [id, pickupDate, returnDate]);

  const handleBook = async (e) => {
    e.preventDefault();
    if (!isAuthenticated) {
      navigate('/login', { state: { from: location } });
      return;
    }
    if (user.role !== 'CUSTOMER') {
      setError('Only customer accounts can submit vehicle reservations.');
      return;
    }
    setSubmitting(true);
    setError('');
    setBookingMessage('');
    try {
      const created = await reservationService.createReservation({
        vehicleId: Number(id),
        pickupDate,
        returnDate,
        notes: notes.trim() || null,
      });
      setBookingMessage(
        `Reservation #${created.id} submitted! Total estimate: ${formatCurrency(created.totalEstimatedCost)}. Status: PENDING approval.`
      );
      setAvailability(null);
      setNotes('');
    } catch (err) {
      setError(extractErrorMessage(err, 'Reservation submission failed'));
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) return <LoadingSpinner label="Loading vehicle details…" />;
  if (!vehicle) {
    return (
      <div className="max-w-3xl mx-auto px-4 py-12">
        <AlertBanner variant="error" message={error || 'Vehicle not found'} />
        <Link to="/vehicles" className="mt-4 inline-flex items-center gap-1.5 text-sm font-medium text-brand-600">
          <ArrowLeft className="w-4 h-4" /> Back to fleet
        </Link>
      </div>
    );
  }

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 py-8">
      <Link
        to="/vehicles"
        className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-600 hover:text-slate-900 mb-6"
      >
        <ArrowLeft className="w-4 h-4" /> Back to Fleet
      </Link>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
        {/* Left: Gallery & specs */}
        <div className="lg:col-span-2 space-y-6">
          <div className="rounded-2xl overflow-hidden bg-white border border-slate-200 shadow-sm">
            <div className="aspect-[16/10] bg-slate-100">
              <img
                src={selectedImage}
                alt={`${vehicle.year} ${vehicle.make} ${vehicle.model}`}
                className="w-full h-full object-cover"
              />
            </div>
            {vehicle.images?.length > 1 && (
              <div className="flex gap-2 p-3 overflow-x-auto border-t border-slate-100">
                {vehicle.images.map((img) => (
                  <button
                    key={img.id}
                    type="button"
                    onClick={() => setSelectedImage(img.imageUrl)}
                    className={`w-24 h-16 rounded-lg overflow-hidden border-2 shrink-0 transition ${
                      selectedImage === img.imageUrl ? 'border-brand-600' : 'border-transparent opacity-75 hover:opacity-100'
                    }`}
                  >
                    <img src={img.imageUrl} alt="Vehicle thumbnail" className="w-full h-full object-cover" />
                  </button>
                ))}
              </div>
            )}
          </div>

          <div className="rounded-2xl bg-white border border-slate-200 p-6 shadow-sm">
            <div className="flex flex-wrap items-start justify-between gap-4 mb-5">
              <div>
                <div className="flex items-center gap-2 mb-1">
                  <span className="text-xs font-semibold uppercase tracking-wider text-brand-600">
                    {vehicle.categoryName}
                  </span>
                  <StatusBadge status={vehicle.status} />
                </div>
                <h1 className="text-2xl font-bold text-slate-900">
                  {vehicle.year} {vehicle.make} {vehicle.model}
                </h1>
                <p className="text-sm text-slate-500 font-mono">
                  Plate: {vehicle.licensePlate} • Mileage: {vehicle.currentMileage.toLocaleString()} km
                </p>
              </div>
              <div className="text-right">
                <p className="text-3xl font-extrabold text-brand-700">{formatCurrency(vehicle.dailyRate)}</p>
                <p className="text-xs text-slate-500">per day</p>
              </div>
            </div>

            <div className="grid grid-cols-3 gap-4 border-t border-slate-100 pt-5 text-sm">
              <div className="flex items-center gap-2.5 text-slate-700">
                <Users className="w-5 h-5 text-slate-400" />
                <div>
                  <p className="text-xs text-slate-500">Seating</p>
                  <p className="font-semibold">{vehicle.seatingCapacity} passengers</p>
                </div>
              </div>
              <div className="flex items-center gap-2.5 text-slate-700">
                <Gauge className="w-5 h-5 text-slate-400" />
                <div>
                  <p className="text-xs text-slate-500">Transmission</p>
                  <p className="font-semibold capitalize">{vehicle.transmission.toLowerCase()}</p>
                </div>
              </div>
              <div className="flex items-center gap-2.5 text-slate-700">
                <Fuel className="w-5 h-5 text-slate-400" />
                <div>
                  <p className="text-xs text-slate-500">Fuel</p>
                  <p className="font-semibold capitalize">{vehicle.fuelType.toLowerCase()}</p>
                </div>
              </div>
            </div>
          </div>
        </div>

        {/* Right: Availability & Reservation box */}
        <div className="lg:col-span-1">
          <form
            onSubmit={handleBook}
            className="rounded-2xl bg-white border border-slate-200 p-6 shadow-sm space-y-4 sticky top-24"
          >
            <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
              <CalendarCheck className="w-5 h-5 text-brand-600" />
              Reserve This Vehicle
            </h2>

            {bookingMessage && (
              <div className="space-y-2">
                <AlertBanner variant="success" message={bookingMessage} />
                <Link
                  to="/customer/reservations"
                  className="block text-center text-xs font-semibold text-brand-600 hover:underline"
                >
                  View in My Reservations →
                </Link>
              </div>
            )}

            {error && <AlertBanner variant="error" message={error} onDismiss={() => setError('')} />}

            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">Pickup Date</label>
              <input
                type="date"
                required
                min={todayIso()}
                value={pickupDate}
                onChange={(e) => setPickupDate(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-brand-600 focus:outline-none focus:ring-2 focus:ring-brand-100"
              />
            </div>

            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">Return Date</label>
              <input
                type="date"
                required
                min={pickupDate || todayIso()}
                value={returnDate}
                onChange={(e) => setReturnDate(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-brand-600 focus:outline-none focus:ring-2 focus:ring-brand-100"
              />
            </div>

            {checking && <p className="text-xs text-slate-500">Checking live availability…</p>}

            {availability && (
              <div
                className={`rounded-xl border p-4 text-sm ${
                  availability.available
                    ? 'bg-emerald-50 border-emerald-200 text-emerald-900'
                    : 'bg-rose-50 border-rose-200 text-rose-900'
                }`}
              >
                <p className="font-semibold flex items-center gap-1.5 mb-2">
                  {availability.available ? (
                    <>
                      <CheckCircle2 className="w-4 h-4 text-emerald-600" /> Available for selected dates
                    </>
                  ) : (
                    <>
                      <XCircle className="w-4 h-4 text-rose-600" /> Unavailable
                    </>
                  )}
                </p>
                {availability.reason && <p className="text-xs mb-2">{availability.reason}</p>}
                <div className="flex justify-between text-xs pt-2 border-t border-current/15">
                  <span>
                    {formatCurrency(availability.dailyRate)} × {availability.rentalDays}{' '}
                    {availability.rentalDays === 1 ? 'day' : 'days'}
                  </span>
                  <span className="font-bold text-sm">{formatCurrency(availability.estimatedCost)}</span>
                </div>
              </div>
            )}

            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">Notes (optional)</label>
              <textarea
                rows={2}
                maxLength={500}
                placeholder="Child seat, estimated arrival time…"
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-brand-600 focus:outline-none focus:ring-2 focus:ring-brand-100"
              />
            </div>

            <button
              type="submit"
              disabled={submitting || checking || !availability?.available}
              className="w-full rounded-lg bg-brand-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-50 transition"
            >
              {!isAuthenticated
                ? 'Sign in to Reserve'
                : submitting
                  ? 'Submitting…'
                  : 'Submit Reservation Request'}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}

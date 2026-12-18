import { Link } from 'react-router-dom';
import { Fuel, Gauge, Users } from 'lucide-react';
import { formatCurrency } from '../utils/formatters';
import StatusBadge from './StatusBadge';

export default function VehicleCard({ vehicle, queryString = '' }) {
  const imgUrl =
    vehicle.primaryImageUrl ||
    `https://placehold.co/800x500?text=${encodeURIComponent(`${vehicle.make} ${vehicle.model}`)}`;

  return (
    <div className="group rounded-2xl bg-white border border-slate-200 overflow-hidden shadow-sm hover:shadow-md transition flex flex-col">
      <div className="relative aspect-[16/10] bg-slate-100 overflow-hidden">
        <img
          src={imgUrl}
          alt={`${vehicle.year} ${vehicle.make} ${vehicle.model}`}
          className="w-full h-full object-cover group-hover:scale-105 transition duration-300"
        />
        <div className="absolute top-3 left-3">
          <span className="rounded-full bg-white/95 px-2.5 py-1 text-xs font-semibold text-slate-800 shadow-sm">
            {vehicle.categoryName}
          </span>
        </div>
        {vehicle.status && vehicle.status !== 'AVAILABLE' && (
          <div className="absolute top-3 right-3">
            <StatusBadge status={vehicle.status} />
          </div>
        )}
      </div>

      <div className="p-5 flex-1 flex flex-col">
        <div className="flex items-start justify-between gap-2 mb-3">
          <div>
            <h3 className="font-bold text-slate-900">
              {vehicle.year} {vehicle.make} {vehicle.model}
            </h3>
            <p className="text-xs text-slate-500 font-mono">{vehicle.licensePlate}</p>
          </div>
          <div className="text-right shrink-0">
            <p className="text-lg font-bold text-brand-700">{formatCurrency(vehicle.dailyRate)}</p>
            <p className="text-[11px] text-slate-500">per day</p>
          </div>
        </div>

        <div className="grid grid-cols-3 gap-2 text-xs text-slate-600 mb-5">
          <div className="flex items-center gap-1.5">
            <Users className="w-3.5 h-3.5 text-slate-400" />
            <span>{vehicle.seatingCapacity} seats</span>
          </div>
          <div className="flex items-center gap-1.5">
            <Gauge className="w-3.5 h-3.5 text-slate-400" />
            <span className="capitalize">{vehicle.transmission.toLowerCase()}</span>
          </div>
          <div className="flex items-center gap-1.5">
            <Fuel className="w-3.5 h-3.5 text-slate-400" />
            <span className="capitalize">{vehicle.fuelType.toLowerCase()}</span>
          </div>
        </div>

        <Link
          to={`/vehicles/${vehicle.id}${queryString}`}
          className="mt-auto w-full text-center rounded-lg bg-brand-900 px-4 py-2.5 text-sm font-medium text-white hover:bg-brand-600 transition"
        >
          View Details &amp; Book
        </Link>
      </div>
    </div>
  );
}

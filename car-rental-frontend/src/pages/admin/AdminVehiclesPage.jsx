import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { ImagePlus, Pencil, Plus, Trash2 } from 'lucide-react';
import { vehicleService } from '../../services/vehicleService';
import { extractErrorMessage } from '../../services/api';
import { formatCurrency } from '../../utils/formatters';
import LoadingSpinner from '../../components/LoadingSpinner';
import AlertBanner from '../../components/AlertBanner';
import StatusBadge from '../../components/StatusBadge';
import Modal from '../../components/Modal';
import FormField, { inputClass } from '../../components/FormField';

const vehicleSchema = z.object({
  categoryId: z.coerce.number().int().positive('Category is required'),
  make: z.string().trim().min(1, 'Make is required').max(60),
  model: z.string().trim().min(1, 'Model is required').max(60),
  year: z.coerce.number().int().min(1980).max(new Date().getFullYear() + 1),
  licensePlate: z.string().trim().min(2, 'License plate is required').max(25),
  vin: z.string().trim().min(5, 'VIN is required').max(30),
  transmission: z.enum(['AUTOMATIC', 'MANUAL']),
  fuelType: z.enum(['PETROL', 'DIESEL', 'HYBRID', 'ELECTRIC']),
  seatingCapacity: z.coerce.number().int().min(1).max(20),
  dailyRate: z.coerce.number().positive('Rate must be > 0'),
  currentMileage: z.coerce.number().int().min(0),
});

export default function AdminVehiclesPage() {
  const [vehicles, setVehicles] = useState([]);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState(null);

  const [imageModalVehicle, setImageModalVehicle] = useState(null);
  const [imageUrl, setImageUrl] = useState('');
  const [isPrimary, setIsPrimary] = useState(true);

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({ resolver: zodResolver(vehicleSchema) });

  const load = async () => {
    setLoading(true);
    try {
      const [veh, cats] = await Promise.all([
        vehicleService.listVehicles({ status: 'ALL' }),
        vehicleService.listCategories(),
      ]);
      setVehicles(veh);
      setCategories(cats);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load fleet'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const openCreate = () => {
    setEditing(null);
    reset({
      categoryId: categories[0]?.id || 1,
      make: '',
      model: '',
      year: new Date().getFullYear(),
      licensePlate: '',
      vin: '',
      transmission: 'AUTOMATIC',
      fuelType: 'PETROL',
      seatingCapacity: 5,
      dailyRate: 60,
      currentMileage: 0,
    });
    setModalOpen(true);
  };

  const openEdit = (v) => {
    setEditing(v);
    reset({
      categoryId: v.categoryId,
      make: v.make,
      model: v.model,
      year: v.year,
      licensePlate: v.licensePlate,
      vin: v.vin,
      transmission: v.transmission,
      fuelType: v.fuelType,
      seatingCapacity: v.seatingCapacity,
      dailyRate: v.dailyRate,
      currentMileage: v.currentMileage,
    });
    setModalOpen(true);
  };

  const onSave = async (values) => {
    setError('');
    setSuccess('');
    try {
      if (editing) {
        await vehicleService.updateVehicle(editing.id, values);
        setSuccess(`Updated ${values.make} ${values.model}.`);
      } else {
        await vehicleService.createVehicle(values);
        setSuccess(`Added ${values.make} ${values.model} to fleet.`);
      }
      setModalOpen(false);
      await load();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to save vehicle'));
    }
  };

  const handleStatusChange = async (id, nextStatus) => {
    setError('');
    setSuccess('');
    try {
      await vehicleService.updateVehicleStatus(id, nextStatus);
      setSuccess(`Vehicle #${id} status changed to ${nextStatus}.`);
      await load();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to update status'));
    }
  };

  const handleDelete = async (v) => {
    if (!window.confirm(`Delete or retire ${v.year} ${v.make} ${v.model}?`)) return;
    setError('');
    setSuccess('');
    try {
      const res = await vehicleService.deleteVehicle(v.id);
      setSuccess(res.message);
      await load();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to delete vehicle'));
    }
  };

  const openImages = async (v) => {
    try {
      const detail = await vehicleService.getVehicle(v.id);
      setImageModalVehicle(detail);
      setImageUrl('');
      setIsPrimary(true);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load vehicle images'));
    }
  };

  const handleAddImage = async (e) => {
    e.preventDefault();
    if (!imageUrl.trim()) return;
    setError('');
    try {
      await vehicleService.addVehicleImage(imageModalVehicle.id, {
        imageUrl: imageUrl.trim(),
        isPrimary,
      });
      const updated = await vehicleService.getVehicle(imageModalVehicle.id);
      setImageModalVehicle(updated);
      setImageUrl('');
      await load();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to add image'));
    }
  };

  const handleDeleteImage = async (imageId) => {
    try {
      await vehicleService.deleteVehicleImage(imageModalVehicle.id, imageId);
      const updated = await vehicleService.getVehicle(imageModalVehicle.id);
      setImageModalVehicle(updated);
      await load();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to delete image'));
    }
  };

  if (loading) return <LoadingSpinner label="Loading fleet vehicles…" />;

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Fleet Vehicles</h1>
          <p className="text-sm text-slate-500">Add, edit, retire, update status, and manage vehicle photos</p>
        </div>
        <button
          onClick={openCreate}
          className="inline-flex items-center gap-2 rounded-lg bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700 transition"
        >
          <Plus className="w-4 h-4" />
          Add Vehicle
        </button>
      </div>

      <AlertBanner variant="error" message={error} onDismiss={() => setError('')} />
      <AlertBanner variant="success" message={success} onDismiss={() => setSuccess('')} />

      <div className="rounded-2xl bg-white border border-slate-200 shadow-sm overflow-x-auto">
        <table className="w-full text-sm text-left">
          <thead className="bg-slate-50 text-xs uppercase text-slate-500 border-b border-slate-200">
            <tr>
              <th className="px-4 py-3">Vehicle</th>
              <th className="px-4 py-3">Category</th>
              <th className="px-4 py-3">Rate / Day</th>
              <th className="px-4 py-3">Mileage</th>
              <th className="px-4 py-3">Status</th>
              <th className="px-4 py-3 text-right">Actions</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {vehicles.map((v) => (
              <tr key={v.id} className="hover:bg-slate-50/70">
                <td className="px-4 py-3.5">
                  <p className="font-semibold text-slate-900">{v.year} {v.make} {v.model}</p>
                  <p className="text-xs text-slate-500 font-mono">{v.licensePlate}</p>
                </td>
                <td className="px-4 py-3.5 text-slate-700">{v.categoryName}</td>
                <td className="px-4 py-3.5 font-semibold text-slate-900">{formatCurrency(v.dailyRate)}</td>
                <td className="px-4 py-3.5 text-slate-600">{v.currentMileage.toLocaleString()} km</td>
                <td className="px-4 py-3.5">
                  <div className="flex items-center gap-2">
                    <StatusBadge status={v.status} />
                    <select
                      value={v.status}
                      onChange={(e) => handleStatusChange(v.id, e.target.value)}
                      className="rounded border border-slate-200 px-1.5 py-1 text-xs text-slate-700"
                    >
                      <option value="AVAILABLE">AVAILABLE</option>
                      <option value="MAINTENANCE">MAINTENANCE</option>
                      <option value="RETIRED">RETIRED</option>
                    </select>
                  </div>
                </td>
                <td className="px-4 py-3.5 text-right space-x-1.5 whitespace-nowrap">
                  <button
                    onClick={() => openImages(v)}
                    className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-100"
                  >
                    <ImagePlus className="w-3.5 h-3.5" /> Photos
                  </button>
                  <button
                    onClick={() => openEdit(v)}
                    className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-100"
                  >
                    <Pencil className="w-3.5 h-3.5" /> Edit
                  </button>
                  <button
                    onClick={() => handleDelete(v)}
                    className="inline-flex items-center gap-1 rounded-lg border border-rose-200 px-2 py-1.5 text-xs font-medium text-rose-700 hover:bg-rose-50"
                  >
                    <Trash2 className="w-3.5 h-3.5" /> Remove
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {/* Add/Edit Vehicle Modal */}
      <Modal
        open={modalOpen}
        title={editing ? 'Edit Vehicle' : 'Add Vehicle'}
        onClose={() => setModalOpen(false)}
        maxWidth="max-w-2xl"
      >
        <form onSubmit={handleSubmit(onSave)} className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <FormField label="Category" required error={errors.categoryId?.message}>
            <select className={inputClass(Boolean(errors.categoryId))} {...register('categoryId')}>
              {categories.map((c) => (
                <option key={c.id} value={c.id}>{c.name}</option>
              ))}
            </select>
          </FormField>
          <FormField label="Year" required error={errors.year?.message}>
            <input type="number" className={inputClass(Boolean(errors.year))} {...register('year')} />
          </FormField>
          <FormField label="Make" required error={errors.make?.message}>
            <input type="text" className={inputClass(Boolean(errors.make))} {...register('make')} />
          </FormField>
          <FormField label="Model" required error={errors.model?.message}>
            <input type="text" className={inputClass(Boolean(errors.model))} {...register('model')} />
          </FormField>
          <FormField label="License Plate" required error={errors.licensePlate?.message}>
            <input type="text" className={inputClass(Boolean(errors.licensePlate))} {...register('licensePlate')} />
          </FormField>
          <FormField label="VIN" required error={errors.vin?.message}>
            <input type="text" className={inputClass(Boolean(errors.vin))} {...register('vin')} />
          </FormField>
          <FormField label="Transmission" required error={errors.transmission?.message}>
            <select className={inputClass(Boolean(errors.transmission))} {...register('transmission')}>
              <option value="AUTOMATIC">Automatic</option>
              <option value="MANUAL">Manual</option>
            </select>
          </FormField>
          <FormField label="Fuel Type" required error={errors.fuelType?.message}>
            <select className={inputClass(Boolean(errors.fuelType))} {...register('fuelType')}>
              <option value="PETROL">Petrol</option>
              <option value="DIESEL">Diesel</option>
              <option value="HYBRID">Hybrid</option>
              <option value="ELECTRIC">Electric</option>
            </select>
          </FormField>
          <FormField label="Seats" required error={errors.seatingCapacity?.message}>
            <input type="number" className={inputClass(Boolean(errors.seatingCapacity))} {...register('seatingCapacity')} />
          </FormField>
          <FormField label="Daily Rate ($)" required error={errors.dailyRate?.message}>
            <input type="number" step="0.01" className={inputClass(Boolean(errors.dailyRate))} {...register('dailyRate')} />
          </FormField>
          <FormField label="Current Mileage (km)" required error={errors.currentMileage?.message}>
            <input type="number" className={inputClass(Boolean(errors.currentMileage))} {...register('currentMileage')} />
          </FormField>

          <div className="sm:col-span-2 flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setModalOpen(false)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700">
              Cancel
            </button>
            <button type="submit" disabled={isSubmitting} className="rounded-lg bg-brand-600 px-5 py-2 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-60">
              {isSubmitting ? 'Saving…' : 'Save Vehicle'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Vehicle Photos Modal */}
      <Modal
        open={Boolean(imageModalVehicle)}
        title={imageModalVehicle ? `Photos — ${imageModalVehicle.year} ${imageModalVehicle.make} ${imageModalVehicle.model}` : 'Photos'}
        onClose={() => setImageModalVehicle(null)}
      >
        {imageModalVehicle && (
          <div className="space-y-4">
            <form onSubmit={handleAddImage} className="space-y-3">
              <FormField label="Image URL (http:// or https://)" required>
                <input
                  type="url"
                  value={imageUrl}
                  onChange={(e) => setImageUrl(e.target.value)}
                  placeholder="https://example.com/photo.jpg"
                  className={inputClass(false)}
                />
              </FormField>
              <label className="flex items-center gap-2 text-sm text-slate-700">
                <input type="checkbox" checked={isPrimary} onChange={(e) => setIsPrimary(e.target.checked)} />
                Set as primary image
              </label>
              <button type="submit" className="rounded-lg bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700">
                Add Image
              </button>
            </form>

            <div className="grid grid-cols-2 gap-3 pt-2">
              {imageModalVehicle.images?.map((img) => (
                <div key={img.id} className="rounded-xl border border-slate-200 overflow-hidden">
                  <img src={img.imageUrl} alt="Vehicle" className="w-full h-24 object-cover" />
                  <div className="p-2 flex items-center justify-between text-xs">
                    <span className={img.isPrimary ? 'font-semibold text-brand-700' : 'text-slate-500'}>
                      {img.isPrimary ? 'Primary' : 'Gallery'}
                    </span>
                    <button
                      onClick={() => handleDeleteImage(img.id)}
                      className="text-rose-600 hover:underline"
                    >
                      Delete
                    </button>
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}

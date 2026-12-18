import api from './api';

export const rentalService = {
  async recordPickup(payload) {
    const res = await api.post('/rentals/pickup', payload);
    return res.data.data;
  },
  async recordReturn(rentalId, payload) {
    const res = await api.post(`/rentals/${rentalId}/return`, payload);
    return res.data.data;
  },
  async listAllRentals(status) {
    const params = status ? { status } : {};
    const res = await api.get('/rentals', { params });
    return res.data.data;
  },
  async listMyRentals() {
    const res = await api.get('/rentals/my');
    return res.data.data;
  },
  async reportMaintenance(payload) {
    const res = await api.post('/rentals/maintenance', payload);
    return res.data.data;
  },
  async listMaintenance(params = {}) {
    const cleanParams = Object.fromEntries(
      Object.entries(params).filter(([, v]) => v !== '' && v !== null && v !== undefined)
    );
    const res = await api.get('/rentals/maintenance', { params: cleanParams });
    return res.data.data;
  },
};

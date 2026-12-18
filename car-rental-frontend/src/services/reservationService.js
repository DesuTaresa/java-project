import api from './api';

export const reservationService = {
  async checkAvailability({ vehicleId, pickupDate, returnDate }) {
    const res = await api.get('/reservations/check-availability', {
      params: { vehicleId, pickupDate, returnDate },
    });
    return res.data.data;
  },
  async createReservation(payload) {
    const res = await api.post('/reservations', payload);
    return res.data.data;
  },
  async listMyReservations() {
    const res = await api.get('/reservations/my');
    return res.data.data;
  },
  async listAllReservations(params = {}) {
    const cleanParams = Object.fromEntries(
      Object.entries(params).filter(([, v]) => v !== '' && v !== null && v !== undefined)
    );
    const res = await api.get('/reservations', { params: cleanParams });
    return res.data.data;
  },
  async getReservation(id) {
    const res = await api.get(`/reservations/${id}`);
    return res.data.data;
  },
  async approveReservation(id) {
    const res = await api.patch(`/reservations/${id}/approve`);
    return res.data.data;
  },
  async rejectReservation(id, rejectionReason) {
    const res = await api.patch(`/reservations/${id}/reject`, { rejectionReason });
    return res.data.data;
  },
  async cancelReservation(id) {
    const res = await api.patch(`/reservations/${id}/cancel`);
    return res.data.data;
  },
};

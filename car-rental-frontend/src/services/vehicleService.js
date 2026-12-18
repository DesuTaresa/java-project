import api from './api';

export const vehicleService = {
  async listCategories() {
    const res = await api.get('/categories');
    return res.data.data;
  },
  async createCategory(payload) {
    const res = await api.post('/categories', payload);
    return res.data.data;
  },
  async updateCategory(id, payload) {
    const res = await api.put(`/categories/${id}`, payload);
    return res.data.data;
  },
  async deleteCategory(id) {
    const res = await api.delete(`/categories/${id}`);
    return res.data;
  },
  async listVehicles(params = {}) {
    const cleanParams = Object.fromEntries(
      Object.entries(params).filter(([, v]) => v !== '' && v !== null && v !== undefined)
    );
    const res = await api.get('/vehicles', { params: cleanParams });
    return res.data.data;
  },
  async getVehicle(id) {
    const res = await api.get(`/vehicles/${id}`);
    return res.data.data;
  },
  async createVehicle(payload) {
    const res = await api.post('/vehicles', payload);
    return res.data.data;
  },
  async updateVehicle(id, payload) {
    const res = await api.put(`/vehicles/${id}`, payload);
    return res.data.data;
  },
  async updateVehicleStatus(id, status) {
    const res = await api.patch(`/vehicles/${id}/status`, { status });
    return res.data.data;
  },
  async deleteVehicle(id) {
    const res = await api.delete(`/vehicles/${id}`);
    return res.data;
  },
  async addVehicleImage(vehicleId, payload) {
    const res = await api.post(`/vehicles/${vehicleId}/images`, payload);
    return res.data.data;
  },
  async deleteVehicleImage(vehicleId, imageId) {
    const res = await api.delete(`/vehicles/${vehicleId}/images/${imageId}`);
    return res.data;
  },
};

import api from './api';

export const adminService = {
  async getDashboardStats() {
    const res = await api.get('/admin/dashboard/stats');
    return res.data.data;
  },
  async listCustomers() {
    const res = await api.get('/admin/customers');
    return res.data.data;
  },
  async updateUserStatus(userId, active) {
    const res = await api.patch(`/admin/users/${userId}/status`, { active });
    return res.data.data;
  },
  async listStaff() {
    const res = await api.get('/admin/staff');
    return res.data.data;
  },
  async createStaff(payload) {
    const res = await api.post('/admin/staff', payload);
    return res.data.data;
  },
  async getProfile() {
    const res = await api.get('/users/profile');
    return res.data.data;
  },
  async updateProfile(payload) {
    const res = await api.put('/users/profile', payload);
    return res.data.data;
  },
};

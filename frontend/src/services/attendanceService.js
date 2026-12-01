import api from './api';

export const attendanceService = {
  async checkIn(timeZone) {
    const response = await api.post('/api/attendance/check-in', { timeZone });
    return response.data;
  },

  async checkOut(summary) {
    const response = await api.post('/api/attendance/check-out', { summary });
    return response.data;
  },

  async getCurrent(timeZone) {
    const response = await api.get('/api/attendance/current', {
      params: { timeZone }
    });
    return response.data;
  },

  async getHistory() {
    const response = await api.get('/api/attendance/history');
    return response.data;
  },

  async getWorkspaceAttendance(workspaceId, date) {
    const response = await api.get(`/api/attendance/workspaces/${workspaceId}`, {
      params: { date }
    });
    return response.data;
  }
};

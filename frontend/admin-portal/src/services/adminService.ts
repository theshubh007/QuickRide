import api from './api';

export interface SystemMetrics {
  activeRides: number;
  availableDrivers: number;
  totalUsers: number;
  apiLatency: number;
  errorRate: number;
}

export interface User {
  id: string;
  email: string;
  name: string;
  phone: string;
  role: 'RIDER' | 'DRIVER' | 'ADMIN';
  status: 'ACTIVE' | 'SUSPENDED';
  rating: number;
  totalRides: number;
  createdAt: string;
}

export interface Ride {
  id: string;
  riderId: string;
  driverId?: string;
  riderName: string;
  driverName?: string;
  pickup: {
    lat: number;
    lng: number;
    address: string;
  };
  dropoff: {
    lat: number;
    lng: number;
    address: string;
  };
  status: 'REQUESTED' | 'ASSIGNED' | 'ACCEPTED' | 'STARTED' | 'COMPLETED' | 'CANCELLED';
  fare: number;
  distance: number;
  createdAt: string;
  completedAt?: string;
}

export interface SystemConfig {
  pricingMultiplier: number;
  matchingRadius: number;
  surgeEnabled: boolean;
}

export const adminService = {
  // Dashboard metrics
  getSystemMetrics: async (): Promise<SystemMetrics> => {
    const response = await api.get<SystemMetrics>('/admin/dashboard/metrics');
    return response.data;
  },

  // User management
  getUsers: async (params?: { role?: string; status?: string; search?: string }): Promise<User[]> => {
    const response = await api.get<User[]>('/admin/users', { params });
    return response.data;
  },

  getUserById: async (userId: string): Promise<User> => {
    const response = await api.get<User>(`/admin/users/${userId}`);
    return response.data;
  },

  updateUserStatus: async (userId: string, status: 'ACTIVE' | 'SUSPENDED'): Promise<void> => {
    await api.put(`/admin/users/${userId}/status`, { status });
  },

  // Ride monitoring
  getRides: async (params?: { status?: string; startDate?: string; endDate?: string }): Promise<Ride[]> => {
    const response = await api.get<Ride[]>('/admin/rides', { params });
    return response.data;
  },

  getRideById: async (rideId: string): Promise<Ride> => {
    const response = await api.get<Ride>(`/admin/rides/${rideId}`);
    return response.data;
  },

  // System configuration
  getSystemConfig: async (): Promise<SystemConfig> => {
    const response = await api.get<SystemConfig>('/admin/config');
    return response.data;
  },

  updateSystemConfig: async (config: Partial<SystemConfig>): Promise<SystemConfig> => {
    const response = await api.put<SystemConfig>('/admin/config', config);
    return response.data;
  },
};
